package app.badcat.client.storage

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.LegadoBook
import app.badcat.engine.LegadoBookChapter
import app.badcat.engine.LegadoUpstreamModelJson
import app.badcat.engine.LegadoUpstreamBookSource
import com.google.gson.JsonParser
import android.content.Context
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoCoreRoomPersistenceTest {
    @Test
    fun bookChapterAndSearchRawJsonSurviveRoomRoundTripAndCascadeDelete() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"book-1","name":"Novel","author":"Author","futureBookField":{"v":7}}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"chapter-1","bookUrl":"book-1","title":"Chapter","index":0,"futureChapterField":"keep"}"""
            )
            store.replaceBookAndChapters(book, listOf(chapter))

            val loadedBook = store.book("book-1")
            assertNotNull(loadedBook)
            val bookWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loadedBook!!.rawJson, loadedBook)
            ).asJsonObject
            assertEquals(7, bookWire.getAsJsonObject("futureBookField").get("v").asInt)

            val loadedChapters = store.chapters("book-1")
            assertEquals(1, loadedChapters.size)
            val chapterWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loadedChapters.single().rawJson, loadedChapters.single())
            ).asJsonObject
            assertEquals("keep", chapterWire.get("futureChapterField").asString)

            val sourceProjection = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"source-1","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(sourceProjection)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity("source-1", sourceProjection.rawJson))
            )
            val search = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"search-1","origin":"source-1","originName":"Source","name":"Search","author":"Author","tocUrl":"toc","futureSearchField":true}"""
            )
            store.saveSearchBooks(listOf(search))
            val loadedSearch = store.searchBooks("source-1").single()
            val searchWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loadedSearch.rawJson, loadedSearch)
            ).asJsonObject
            assertTrue(searchWire.get("futureSearchField").asBoolean)

            db.books().delete("book-1")
            assertTrue(store.chapters("book-1").isEmpty())
            assertEquals(null, db.bookRaw().get("book-1"))
            assertTrue(db.chapterRaw().byBook("book-1").isEmpty())
            db.bookSources().delete("source-1")
            assertTrue(store.searchBooks("source-1").isEmpty())
            assertEquals(null, db.searchBookRaw().get("search-1"))
        } finally {
            db.close()
        }
    }


    @Test
    fun directBookSourceRawLookupIsScopedToRequestedTypedRawPair() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val goodRaw = """{"bookSourceUrl":"lookup-good","bookSourceName":"Good","future":{"keep":7}}"""
            val good = LegadoUpstreamBookSource.decode(goodRaw)
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(good)))
            db.bookSourceRaw().insertAll(listOf(LegadoBookSourceRawEntity("lookup-good", goodRaw)))

            val badRaw = """{"bookSourceUrl":"lookup-bad","bookSourceName":"Raw name"}"""
            val bad = LegadoUpstreamBookSource.decode(badRaw)
            val mismatchedTyped = LegadoRoomEntityMapper.bookSource(bad).copy(bookSourceName = "Typed name")
            db.bookSources().insertAll(listOf(mismatchedTyped))
            db.bookSourceRaw().insertAll(listOf(LegadoBookSourceRawEntity("lookup-bad", badRaw)))

            val goodResult = catalog.rawJson("lookup-good")
            assertTrue(goodResult is app.badcat.engine.EngineResult.Success)
            assertEquals(goodRaw, (goodResult as app.badcat.engine.EngineResult.Success).value)

            val badResult = catalog.rawJson("lookup-bad")
            assertTrue(badResult is app.badcat.engine.EngineResult.Failure)
        } finally {
            db.close()
        }
    }

    @Test
    fun updateChapterAtomicallyMergesTypedEditsAndPreservesUnknownFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"chapter-update-book","name":"Novel","author":"A"}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"chapter-update-url","bookUrl":"chapter-update-book","title":"Original","index":0,"futureChapter":{"keep":"preserved"}}"""
            )
            store.replaceBookAndChapters(book, listOf(chapter))

            val current = store.chapters(book.bookUrl).single()
            val edited = current.copy(title = "Edited title", wordCount = "1234", rawJson = "")
            assertTrue(store.updateChapter(edited))

            val loaded = store.chapters(book.bookUrl).single()
            assertEquals("Edited title", loaded.title)
            assertEquals("1234", loaded.wordCount)
            val persistedRaw = db.chapterRaw().get(book.bookUrl, chapter.url)!!
            val wire = JsonParser.parseString(persistedRaw.rawJson).asJsonObject
            assertEquals("Edited title", wire.get("title").asString)
            assertEquals("preserved", wire.getAsJsonObject("futureChapter").get("keep").asString)

            val invalidIdentity = edited.copy(
                title = "Must not persist",
                rawJson = """{"url":"wrong-url","bookUrl":"chapter-update-book","title":"Must not persist","index":0}""",
            )
            assertTrue(runCatching { store.updateChapter(invalidIdentity) }.isFailure)
            assertEquals("Edited title", store.chapters(book.bookUrl).single().title)
            assertFalse(store.updateChapter(edited.copy(url = "missing-chapter")))
        } finally {
            db.close()
        }
    }

    @Test
    fun synchronousChapterUpdateMatchesPinnedBlockingStoreContract() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"blocking-chapter-book","name":"Novel","author":"A"}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"blocking-chapter-url","bookUrl":"blocking-chapter-book","title":"Before","index":0,"futureField":{"keep":true}}"""
            )
            store.replaceBookAndChapters(book, listOf(chapter))
            val current = store.chapters(book.bookUrl).single()
            assertTrue(store.updateChapterBlocking(current.copy(title = "After", rawJson = "")))

            val loaded = store.chapters(book.bookUrl).single()
            assertEquals("After", loaded.title)
            val raw = db.chapterRaw().get(book.bookUrl, chapter.url)!!
            val wire = JsonParser.parseString(raw.rawJson).asJsonObject
            assertEquals("After", wire.get("title").asString)
            assertTrue(wire.getAsJsonObject("futureField").get("keep").asBoolean)
        } finally {
            db.close()
        }
    }

    @Test
    fun completeBookReadReturnsOrderedLosslessRowsAndRejectsMissingRawExtension() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            store.saveBook(
                LegadoUpstreamModelJson.decodeBook(
                    """{"bookUrl":"book-order-2","name":"Second","author":"A","order":2,"futureBook":{"keep":"second"}}"""
                )
            )
            store.saveBook(
                LegadoUpstreamModelJson.decodeBook(
                    """{"bookUrl":"book-order-1","name":"First","author":"A","order":1,"futureBook":{"keep":"first"}}"""
                )
            )

            val books = store.books()
            assertEquals(listOf("book-order-1", "book-order-2"), books.map { it.bookUrl })
            val secondWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(books[1].rawJson, books[1])
            ).asJsonObject
            assertEquals("second", secondWire.getAsJsonObject("futureBook").get("keep").asString)

            db.bookRaw().delete("book-order-2")
            val missingRaw = runCatching { store.books() }
            assertTrue("A complete Book read must reject missing raw extensions", missingRaw.isFailure)
        } finally {
            db.close()
        }
    }

    @Test
    fun bookSnapshotReadsBookAndOrderedTocAsOneLosslessSnapshot() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"atomic-snapshot-book","name":"Snapshot Novel","author":"A","futureBook":{"keep":11}}"""
            )
            val first = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"snapshot-chapter-1","bookUrl":"atomic-snapshot-book","title":"First","index":1,"futureChapter":{"keep":"one"}}"""
            )
            val second = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"snapshot-chapter-0","bookUrl":"atomic-snapshot-book","title":"Opening","index":0,"futureChapter":{"keep":"zero"}}"""
            )
            store.replaceBookAndChapters(book, listOf(first, second))

            val snapshot = store.bookSnapshot(book.bookUrl)!!
            assertEquals(book.bookUrl, snapshot.book.bookUrl)
            assertEquals(listOf("snapshot-chapter-0", "snapshot-chapter-1"), snapshot.chapters.map { it.url })
            val bookWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(snapshot.book.rawJson, snapshot.book)
            ).asJsonObject
            assertEquals(11, bookWire.getAsJsonObject("futureBook").get("keep").asInt)
            val chapterWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(snapshot.chapters.first().rawJson, snapshot.chapters.first())
            ).asJsonObject
            assertEquals("zero", chapterWire.getAsJsonObject("futureChapter").get("keep").asString)
            assertNull(store.bookSnapshot("snapshot-book-does-not-exist"))
        } finally {
            db.close()
        }
    }

    @Test
    fun bookDeletionRejectsMissingOrDivergentChapterRawBeforeCascade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"delete-guard-book","name":"Novel","author":"A","futureBook":{"keep":true}}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"delete-guard-chapter","bookUrl":"delete-guard-book","title":"Chapter","index":0,"futureChapter":{"keep":true}}"""
            )
            store.replaceBookAndChapters(book, listOf(chapter))

            db.chapterRaw().delete(chapter.bookUrl, chapter.url)
            val missingRawFailure = runCatching { store.deleteBook(book.bookUrl) }
            assertTrue("Missing chapter raw must block destructive cascade", missingRawFailure.isFailure)
            assertNotNull(db.books().get(book.bookUrl))
            assertEquals(1, db.chapters().byBook(book.bookUrl).size)

            db.chapterRaw().insertAll(
                listOf(LegadoBookChapterRawEntity(chapter.url, chapter.bookUrl, chapter.rawJson))
            )
            val typed = db.chapters().byBook(book.bookUrl).single()
            db.chapters().update(typed.copy(title = "Typed-only divergence"))
            val divergentFailure = runCatching { store.deleteBook(book.bookUrl) }
            assertTrue("Divergent chapter raw must block destructive cascade", divergentFailure.isFailure)
            assertNotNull(db.bookRaw().get(book.bookUrl))
            assertEquals(1, db.chapterRaw().byBook(book.bookUrl).size)

            db.chapters().update(LegadoRoomEntityMapper.chapter(chapter))
            assertTrue(store.deleteBook(book.bookUrl))
            assertEquals(null, db.books().get(book.bookUrl))
            assertEquals(null, db.bookRaw().get(book.bookUrl))
            assertTrue(db.chapters().byBook(book.bookUrl).isEmpty())
            assertTrue(db.chapterRaw().byBook(book.bookUrl).isEmpty())
            assertTrue(!store.deleteBook(book.bookUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun bookReplacePreservesLocalReadConfigAndCoverOverrides() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoBook(
                bookUrl = "book-2",
                name = "Original",
                author = "Author",
                customCoverUrl = "local-cover",
                persistedCoverUrl = "persisted-cover",
                readConfig = app.badcat.engine.LegadoReadConfig(reverseToc = true),
            )
            store.saveBook(original)
            store.saveBook(original.copy(name = "Updated", customCoverUrl = null, persistedCoverUrl = null, readConfig = null))
            assertEquals(true, store.book("book-2")?.readConfig?.reverseToc)
            store.saveBook(original.copy(bookUrl = "book-2-replaced", name = "Updated", customCoverUrl = null, persistedCoverUrl = null, readConfig = null))
            val loaded = store.book("book-2-replaced")!!
            assertEquals("Updated", loaded.name)
            assertEquals("local-cover", loaded.customCoverUrl)
            assertEquals("persisted-cover", loaded.persistedCoverUrl)
            assertEquals(true, loaded.readConfig?.reverseToc)
            assertEquals(null, store.book("book-2"))

            val changedSourceBook = LegadoBook(
                bookUrl = "book-after-source-change",
                name = "Novel from new source",
                author = "Author",
            )
            val changedSourceChapter = app.badcat.engine.LegadoBookChapter(
                url = "chapter-after-source-change",
                bookUrl = "book-after-source-change",
                title = "New chapter",
                index = 0,
            )
            store.replaceBookAndChapters(
                changedSourceBook,
                listOf(changedSourceChapter),
                previousBookUrl = "book-2-replaced",
            )
            assertEquals(null, store.book("book-2-replaced"))
            val changed = store.book("book-after-source-change")!!
            assertEquals("Novel from new source", changed.name)
            assertEquals("local-cover", changed.customCoverUrl)
            assertEquals(true, changed.readConfig?.reverseToc)
            assertEquals(1, store.chapters("book-after-source-change").size)
        } finally {
            db.close()
        }
    }
    
    @Test
    fun savingBookWithExplicitNullReadConfigRetainsStoredConfigUnknownFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"read-config-retention","name":"Novel","author":"Author","readConfig":{"reverseToc":true,"futureConfig":{"theme":{"custom":7}}}}"""
            )
            store.saveBook(original)

            val refreshed = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"read-config-retention","name":"Novel Updated","author":"Author","readConfig":null,"futureBookField":"keep"}"""
            )
            store.saveBook(refreshed)

            val loaded = store.book("read-config-retention")!!
            assertEquals(true, loaded.readConfig?.reverseToc)
            val exported = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
            ).asJsonObject
            val nested = exported.getAsJsonObject("readConfig")
                .getAsJsonObject("futureConfig")
                .getAsJsonObject("theme")
            assertEquals(7, nested.get("custom").asInt)
            assertEquals("keep", exported.get("futureBookField").asString)
        } finally {
            db.close()
        }
    }

    @Test
    fun changingBookSourceIdentityCarriesForwardMatchingChapterUnknownFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val oldBook = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"old-source-book","name":"Novel","author":"Author"}"""
            )
            val oldChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"shared-chapter-url","bookUrl":"old-source-book","title":"Chapter","index":0,"futureChapter":{"sourceMigration":"keep"}}"""
            )
            store.replaceBookAndChapters(oldBook, listOf(oldChapter))

            val newBook = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"new-source-book","name":"Novel","author":"Author"}"""
            )
            val refreshedChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"shared-chapter-url","bookUrl":"new-source-book","title":"Chapter updated","index":0}"""
            )
            store.replaceBookAndChapters(
                newBook,
                listOf(refreshedChapter),
                previousBookUrl = "old-source-book",
            )

            val loaded = store.chapters("new-source-book").single()
            assertEquals("Chapter updated", loaded.title)
            val wire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
            ).asJsonObject
            assertEquals(
                "keep",
                wire.getAsJsonObject("futureChapter").get("sourceMigration").asString,
            )
            assertEquals(null, store.book("old-source-book"))
        } finally {
            db.close()
        }
    }

    @Test
    fun bookReplacementRejectsMissingPreviousBookRawOrTypedIdentity() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        try {
            val store = LegadoCoreModelStore(db)
            val rawOnlyPrevious = LegadoBookRawEntity(
                "raw-only-previous-book",
                """{"bookUrl":"raw-only-previous-book","name":"Orphan","author":"Author","futureBook":{"keep":true}}""",
            )
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.bookRaw().insert(rawOnlyPrevious)
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            val rawOnlyReplacement = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"replacement-after-raw-orphan","name":"Replacement","author":"Author"}"""
            )
            val rawOnlyFailure = runCatching {
                store.replaceBookAndChapters(
                    rawOnlyReplacement,
                    emptyList(),
                    previousBookUrl = rawOnlyPrevious.bookUrl,
                )
            }
            assertTrue("Raw-only previous Book must block replacement", rawOnlyFailure.isFailure)
            assertNull(db.books().get(rawOnlyReplacement.bookUrl))
            assertEquals(rawOnlyPrevious, db.bookRaw().get(rawOnlyPrevious.bookUrl))

            val typedOnlyPrevious = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"typed-only-previous-book","name":"Typed orphan","author":"Author"}"""
            )
            db.books().insertAll(listOf(LegadoRoomEntityMapper.book(typedOnlyPrevious)))
            val typedOnlyReplacement = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"replacement-after-typed-orphan","name":"Another replacement","author":"Author"}"""
            )
            val typedOnlyFailure = runCatching {
                store.replaceBookAndChapters(
                    typedOnlyReplacement,
                    emptyList(),
                    previousBookUrl = typedOnlyPrevious.bookUrl,
                )
            }
            assertTrue("Typed-only previous Book must block replacement", typedOnlyFailure.isFailure)
            assertNull(db.books().get(typedOnlyReplacement.bookUrl))
            assertNotNull(db.books().get(typedOnlyPrevious.bookUrl))
            assertNull(db.bookRaw().get(typedOnlyPrevious.bookUrl))

            val orphanPreviousUrl = "missing-parent-with-orphan-toc"
            val orphanChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"orphan-previous-chapter","bookUrl":"missing-parent-with-orphan-toc","title":"Orphan chapter","index":0,"futureChapter":{"mustNotAdopt":true}}"""
            )
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.chapters().insertAll(listOf(LegadoRoomEntityMapper.chapter(orphanChapter)))
            db.chapterRaw().insertAll(
                listOf(
                    LegadoBookChapterRawEntity(
                        orphanChapter.url,
                        orphanChapter.bookUrl,
                        LegadoUpstreamModelJson.encodeLossless(orphanChapter.rawJson, orphanChapter),
                    )
                )
            )
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            val orphanTocReplacement = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"replacement-after-orphan-toc","name":"TOC replacement","author":"Author"}"""
            )
            val orphanTocFailure = runCatching {
                store.replaceBookAndChapters(
                    orphanTocReplacement,
                    emptyList(),
                    previousBookUrl = orphanPreviousUrl,
                )
            }
            assertTrue(
                "Orphan chapters without a previous Book parent must block replacement",
                orphanTocFailure.isFailure,
            )
            assertNull(db.books().get(orphanTocReplacement.bookUrl))
            assertEquals(1, db.chapters().byBook(orphanPreviousUrl).size)
            assertEquals(1, db.chapterRaw().byBook(orphanPreviousUrl).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun bookReplacementRejectsDivergentPreviousBookRawWhenTargetAlreadyExists() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val previous = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"previous-book-with-drift","name":"Previous","author":"Author","futureBook":{"keep":true}}"""
            )
            val previousChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"previous-book-chapter","bookUrl":"previous-book-with-drift","title":"Previous chapter","index":0,"futureChapter":{"keep":true}}"""
            )
            val target = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"already-existing-target","name":"Target","author":"Other"}"""
            )
            store.replaceBookAndChapters(previous, listOf(previousChapter))
            store.saveBook(target)

            val divergentRaw = LegadoBookRawEntity(
                previous.bookUrl,
                """{"bookUrl":"previous-book-with-drift","name":"Raw-only changed name","author":"Author","futureBook":{"keep":true}}""",
            )
            db.bookRaw().insert(divergentRaw)

            val replacement = target.copy(name = "Target refreshed", rawJson = "")
            val failure = runCatching {
                store.replaceBookAndChapters(
                    replacement,
                    emptyList(),
                    previousBookUrl = previous.bookUrl,
                )
            }

            assertTrue(
                "A divergent previous Book snapshot must block deletion even when the target already exists",
                failure.isFailure,
            )
            assertEquals("Target", db.books().get(target.bookUrl)?.name)
            assertNotNull(db.bookRaw().get(target.bookUrl))
            assertEquals("Previous", db.books().get(previous.bookUrl)?.name)
            assertEquals(divergentRaw, db.bookRaw().get(previous.bookUrl))
            assertEquals(1, db.chapters().byBook(previous.bookUrl).size)
            assertEquals(1, db.chapterRaw().byBook(previous.bookUrl).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun newBookCreationRejectsOrphanedChapterRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        try {
            val store = LegadoCoreModelStore(db)
            val typedOrphan = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"typed-orphan-chapter","bookUrl":"missing-save-parent","title":"Orphan","index":0,"futureChapter":{"keep":"typed"}}"""
            )
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.chapters().insertAll(listOf(LegadoRoomEntityMapper.chapter(typedOrphan)))
            db.chapterRaw().insertAll(
                listOf(
                    LegadoBookChapterRawEntity(
                        typedOrphan.url,
                        typedOrphan.bookUrl,
                        LegadoUpstreamModelJson.encodeLossless(typedOrphan.rawJson, typedOrphan),
                    )
                )
            )
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            val metadataOnly = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"missing-save-parent","name":"New metadata-only book","author":"Author"}"""
            )
            val saveFailure = runCatching { store.saveBook(metadataOnly) }
            assertTrue("Metadata-only save must not adopt orphan TOC rows", saveFailure.isFailure)
            assertNull(db.books().get(metadataOnly.bookUrl))
            assertEquals(1, db.chapters().byBook(metadataOnly.bookUrl).size)
            assertEquals(1, db.chapterRaw().byBook(metadataOnly.bookUrl).size)

            val rawOnlyOrphan = LegadoBookChapterRawEntity(
                "raw-only-orphan-chapter",
                "missing-snapshot-parent",
                """{"url":"raw-only-orphan-chapter","bookUrl":"missing-snapshot-parent","title":"Orphan","index":0,"futureChapter":{"keep":"raw"}}""",
            )
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.chapterRaw().insertAll(listOf(rawOnlyOrphan))
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            val completeSnapshot = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"missing-snapshot-parent","name":"New snapshot book","author":"Author"}"""
            )
            val replacementChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"replacement-chapter","bookUrl":"missing-snapshot-parent","title":"Replacement","index":0}"""
            )
            val replaceFailure = runCatching {
                store.replaceBookAndChapters(completeSnapshot, listOf(replacementChapter))
            }
            assertTrue("Complete snapshot replacement must not adopt raw-only orphan TOC", replaceFailure.isFailure)
            assertNull(db.books().get(completeSnapshot.bookUrl))
            assertEquals(rawOnlyOrphan, db.chapterRaw().byBook(completeSnapshot.bookUrl).single())
        } finally {
            db.close()
        }
    }

    @Test
    fun nameAuthorIdentityReplacementCarriesForwardChapterUnknownFieldsWithoutPreviousUrl() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val oldBook = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"implicit-old-book","name":"Same Novel","author":"Same Author"}"""
            )
            val oldChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"shared-implicit-chapter","bookUrl":"implicit-old-book","title":"Old chapter","index":0,"futureChapter":{"identityReplacement":"preserve"}}"""
            )
            store.replaceBookAndChapters(oldBook, listOf(oldChapter))

            // The upstream books table has a unique (name, author) index. With no
            // previousBookUrl hint, inserting this new URL REPLACEs the old parent.
            val replacementBook = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"implicit-new-book","name":"Same Novel","author":"Same Author"}"""
            )
            val replacementChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"shared-implicit-chapter","bookUrl":"implicit-new-book","title":"Updated chapter","index":0}"""
            )
            store.replaceBookAndChapters(replacementBook, listOf(replacementChapter))

            assertEquals(null, store.book("implicit-old-book"))
            val loaded = store.chapters("implicit-new-book").single()
            assertEquals("Updated chapter", loaded.title)
            val wire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
            ).asJsonObject
            assertEquals(
                "preserve",
                wire.getAsJsonObject("futureChapter").get("identityReplacement").asString,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun savingBookMetadataDoesNotCascadeDeleteExistingChapters() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"book-preserve-toc","name":"Original","author":"Author","futureBookField":{"keep":true}}"""
            )
            val chapter = app.badcat.engine.LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"chapter-preserve-toc","bookUrl":"book-preserve-toc","title":"Existing chapter","index":0}"""
            )
            store.replaceBookAndChapters(original, listOf(chapter))

            store.saveBook(original.copy(name = "Renamed", latestChapterTitle = "Updated chapter"))

            val updated = store.book("book-preserve-toc")
            assertNotNull(updated)
            assertEquals("Renamed", updated!!.name)
            val updatedWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(updated.rawJson, updated)
            ).asJsonObject
            assertTrue(updatedWire.getAsJsonObject("futureBookField").get("keep").asBoolean)
            val chapters = store.chapters("book-preserve-toc")
            assertEquals(1, chapters.size)
            assertEquals("Existing chapter", chapters.single().title)
        } finally {
            db.close()
        }
    }

    
    @Test
    fun saveBookIdentityReplacementRejectsIncompleteOrDivergentOldTocBeforeCascade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"identity-old-book","name":"Same title","author":"Same author"}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"identity-old-chapter","bookUrl":"identity-old-book","title":"Original chapter","index":0,"futureChapter":{"keep":true}}"""
            )
            store.replaceBookAndChapters(original, listOf(chapter))
            val originalChapter = db.chapters().byBook(original.bookUrl).single()
            val originalRaw = db.chapterRaw().byBook(original.bookUrl).single()
            val replacement = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"identity-new-book","name":"Same title","author":"Same author"}"""
            )

            db.chapterRaw().delete(original.bookUrl, chapter.url)
            val missingRawFailure = runCatching { store.saveBook(replacement) }
            assertTrue("Missing chapter raw must block identity REPLACE", missingRawFailure.isFailure)
            assertNotNull(store.book(original.bookUrl))
            assertEquals(null, store.book(replacement.bookUrl))
            assertTrue(
                "Chapter reads must reject a typed row whose raw extension is missing",
                runCatching { store.chapters(original.bookUrl) }.isFailure,
            )
            assertEquals(1, db.chapters().byBook(original.bookUrl).size)

            db.chapterRaw().insertAll(
                listOf(
                    originalRaw.copy(
                        rawJson = """{"url":"identity-old-chapter","bookUrl":"identity-old-book","title":"Corrupt raw title","index":0}"""
                    )
                )
            )
            val divergentRawFailure = runCatching { store.saveBook(replacement) }
            assertTrue("Divergent chapter raw must block identity REPLACE", divergentRawFailure.isFailure)
            assertNotNull(store.book(original.bookUrl))
            assertEquals(null, store.book(replacement.bookUrl))
            assertEquals(originalChapter, db.chapters().byBook(original.bookUrl).single())

            db.chapterRaw().insertAll(listOf(originalRaw))
            store.saveBook(replacement)
            assertEquals(null, store.book(original.bookUrl))
            assertNotNull(store.book(replacement.bookUrl))
            assertTrue(db.chapters().byBook(original.bookUrl).isEmpty())
            assertEquals(null, db.chapterRaw().byBook(original.bookUrl).firstOrNull())
        } finally {
            db.close()
        }
    }

    @Test
    fun duplicateSearchSnapshotsInOneBatchMergeUnknownFieldsInInputOrder() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"source-duplicate-batch","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )

            val first = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"duplicate-search","origin":"source-duplicate-batch","originName":"Source","name":"First","author":"A","tocUrl":"toc","futureFromFirst":{"keep":1}}"""
            )
            val last = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"duplicate-search","origin":"source-duplicate-batch","originName":"Source","name":"Last","author":"A","tocUrl":"toc","futureFromLast":true}"""
            )
            val store = LegadoCoreModelStore(db)
            store.saveSearchBooks(listOf(first, last))

            val loaded = store.searchBooks("source-duplicate-batch").single()
            assertEquals("Last", loaded.name)
            val wire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
            ).asJsonObject
            assertEquals(1, wire.getAsJsonObject("futureFromFirst").get("keep").asInt)
            assertTrue(wire.get("futureFromLast").asBoolean)
        } finally {
            db.close()
        }
    }

    @Test
    fun blankRawSnapshotsInDuplicateBatchReuseStoredExtensionAndRemainFailClosed() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"source-blank-duplicate","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )

            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"blank-duplicate-search","origin":"source-blank-duplicate","originName":"Source","name":"Original","author":"A","tocUrl":"toc","futureStoredField":{"keep":true}}"""
            )
            store.saveSearchBooks(listOf(original))

            val first = original.copy(name = "First typed snapshot", rawJson = "")
            val last = original.copy(name = "Last typed snapshot", rawJson = "")
            store.saveSearchBooks(listOf(first, last))

            val loaded = store.searchBooks(source.bookSourceUrl).single()
            assertEquals("Last typed snapshot", loaded.name)
            val wire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
            ).asJsonObject
            assertTrue(wire.getAsJsonObject("futureStoredField").get("keep").asBoolean)

            // A duplicate first item with blank rawJson must not bypass the
            // missing-extension guard for a previously persisted typed row.
            db.searchBookRaw().delete(original.bookUrl)
            val failure = runCatching {
                store.saveSearchBooks(listOf(first, last))
            }
            assertTrue("Duplicate blank-raw batch must fail closed", failure.isFailure)
            assertEquals("Last typed snapshot", db.searchBooks().get(original.bookUrl)?.name)
            assertEquals(null, db.searchBookRaw().get(original.bookUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun missingSearchRawExtensionRejectsLossySnapshotOverwrite() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"source-missing-raw","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"missing-raw-search","origin":"source-missing-raw","originName":"Source","name":"Original","author":"A","tocUrl":"toc","futureField":"must-not-be-silently-lost"}"""
            )
            store.saveSearchBooks(listOf(original))
            db.searchBookRaw().delete(original.bookUrl)

            val refreshed = original.copy(name = "Refreshed", rawJson = "")
            var rejected = false
            try {
                store.saveSearchBooks(listOf(refreshed))
            } catch (error: IllegalStateException) {
                rejected = true
            }

            assertTrue("A missing raw extension must reject a lossy overwrite", rejected)
            val readFailure = runCatching { store.searchBooks("source-missing-raw") }
            assertTrue("Search results with missing raw extensions must fail closed", readFailure.isFailure)
            assertEquals("Original", db.searchBooks().get(original.bookUrl)?.name)
            assertEquals(null, db.searchBookRaw().get(original.bookUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun missingBookRawExtensionRejectsReadsAndSnapshotOverwrite() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"missing-book-raw","name":"Original","author":"A","future":"keep"}"""
            )
            store.saveBook(original)
            db.bookRaw().delete(original.bookUrl)

            val readFailure = runCatching { store.book(original.bookUrl) }
            val writeFailure = runCatching {
                store.saveBook(original.copy(name = "Replacement", rawJson = ""))
            }

            assertTrue("A book with a missing raw extension must not be projected as complete", readFailure.isFailure)
            assertTrue("A book with a missing raw extension must reject lossy updates", writeFailure.isFailure)
            assertEquals("Original", db.books().get(original.bookUrl)?.name)
        } finally {
            db.close()
        }
    }

    @Test
    fun missingChapterRawExtensionRejectsReadsAndTocReplacement() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"missing-chapter-raw-book","name":"Novel","author":"A"}"""
            )
            val original = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"missing-chapter-raw","bookUrl":"missing-chapter-raw-book","title":"Original","index":0,"future":"keep"}"""
            )
            store.replaceBookAndChapters(book, listOf(original))
            db.chapterRaw().delete(original.bookUrl, original.url)

            val readFailure = runCatching { store.chapters(book.bookUrl) }
            val writeFailure = runCatching {
                store.replaceBookAndChapters(
                    book.copy(name = "Replacement"),
                    listOf(original.copy(title = "Refreshed", rawJson = "")),
                )
            }

            assertTrue("A chapter with a missing raw extension must not be projected as complete", readFailure.isFailure)
            assertTrue("TOC replacement must reject missing chapter raw data", writeFailure.isFailure)
            assertEquals("Original", db.chapters().byBook(book.bookUrl).single().title)
        } finally {
            db.close()
        }
    }

    @Test
    fun bookSourceCatalogRejectsTypedRowsWithoutRawExtensions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"missing-source-raw","bookSourceName":"Original"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val read = catalog.all()
            val overwrite = catalog.importJson(
                """[{"bookSourceUrl":"missing-source-raw","bookSourceName":"Replacement"}]"""
            )

            assertTrue("Catalog reads must report typed/raw divergence", read is app.badcat.engine.EngineResult.Failure)
            assertTrue("Catalog imports must reject a lossy overwrite", overwrite is app.badcat.engine.EngineResult.Failure)
            assertEquals("Original", db.bookSources().get(source.bookSourceUrl)?.bookSourceName)
        } finally {
            db.close()
        }
    }

    @Test
    fun legacyMigrationMergesFutureFieldsAcrossDuplicateSourceSnapshotsAndIsIdempotent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val backup = java.io.File(legacy.path + ".bak")
        val preserved = java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        try {
            legacy.delete()
            backup.delete()
            preserved.delete()
            legacy.writeText(
                """[{"bookSourceUrl":"duplicate-migration","bookSourceName":"First","futureFirst":{"keep":1}},{"bookSourceUrl":"duplicate-migration","bookSourceName":"Last","futureLast":{"keep":2}}]"""
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val firstRead = catalog.all()

            assertTrue(firstRead is app.badcat.engine.EngineResult.Success)
            assertEquals("Last", db.bookSources().get("duplicate-migration")?.bookSourceName)
            assertEquals(1, db.migrationMarkers().get("legacy-book-source-catalog-v1")?.importedCount)
            val importedRaw = JsonParser.parseString(
                db.bookSourceRaw().get("duplicate-migration")!!.rawJson
            ).asJsonObject
            assertTrue(importedRaw.getAsJsonObject("futureLast").get("keep").asInt == 2)
            assertTrue(
                "Earlier duplicate snapshots must not lose their unknown fields during legacy migration",
                importedRaw.getAsJsonObject("futureFirst").get("keep").asInt == 1,
            )

            val changed = catalog.importJson(
                """[{"bookSourceUrl":"duplicate-migration","bookSourceName":"Room edit"}]"""
            )
            assertTrue(changed is app.badcat.engine.EngineResult.Success)
            legacy.writeText(
                """[{"bookSourceUrl":"duplicate-migration","bookSourceName":"Stale legacy snapshot"}]"""
            )

            val secondRead = catalog.all()

            assertTrue(secondRead is app.badcat.engine.EngineResult.Success)
            assertEquals(
                "Room edit",
                db.bookSources().get("duplicate-migration")?.bookSourceName,
            )
            assertEquals(1, db.migrationMarkers().get("legacy-book-source-catalog-v1")?.importedCount)
        } finally {
            legacy.delete()
            backup.delete()
            preserved.delete()
            db.close()
        }
    }

    @Test
    fun legacyMigrationUpdatesExistingSourceWithoutCascadingSearchBooks() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val interrupted = java.io.File(legacy.path + ".bak")
        val preserved = java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        try {
            legacy.delete()
            interrupted.delete()
            preserved.delete()
            val existing = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"migration-existing-source","bookSourceName":"Room source","futureExisting":{"keep":1}}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(existing)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(existing.bookSourceUrl, existing.rawJson))
            )
            val search = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"migration-existing-search","origin":"migration-existing-source","originName":"Room source","name":"Search result","author":"Author","tocUrl":"toc","time":1,"futureSearch":{"keep":true}}"""
            )
            LegadoCoreModelStore(db).saveSearchBooks(listOf(search))
            legacy.writeText(
                """[{"bookSourceUrl":"migration-existing-source","bookSourceName":"Migrated source","futureFromLegacy":{"keep":2}}]"""
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val result = catalog.all()

            assertTrue(result is app.badcat.engine.EngineResult.Success)
            assertEquals("Migrated source", db.bookSources().get(existing.bookSourceUrl)?.bookSourceName)
            assertNotNull("Migration must not REPLACE the source parent and cascade its SearchBook", db.searchBooks().get(search.bookUrl))
            assertNotNull("SearchBook raw extension must survive source migration", db.searchBookRaw().get(search.bookUrl))
            val sourceWire = JsonParser.parseString(
                db.bookSourceRaw().get(existing.bookSourceUrl)!!.rawJson
            ).asJsonObject
            assertEquals(1, sourceWire.getAsJsonObject("futureExisting").get("keep").asInt)
            assertEquals(2, sourceWire.getAsJsonObject("futureFromLegacy").get("keep").asInt)
            assertEquals(1, db.migrationMarkers().get("legacy-book-source-catalog-v1")?.importedCount)
        } finally {
            legacy.delete()
            interrupted.delete()
            preserved.delete()
            db.close()
        }
    }

    @Test
    fun legacyMigrationCanRetryAfterCorruptInputWithoutWritingMarker() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val backup = java.io.File(legacy.path + ".bak")
        val preserved = java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        try {
            legacy.delete()
            backup.delete()
            preserved.delete()
            legacy.writeText("""[{"bookSourceUrl":""")
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val failed = catalog.all()
            assertTrue("Corrupt legacy JSON must fail migration", failed is app.badcat.engine.EngineResult.Failure)
            assertFalse("Malformed input must not occupy the one-time preservation backup", preserved.exists())
            assertNull("A failed decode must not write the migration marker", db.migrationMarkers().get("legacy-book-source-catalog-v1"))
            assertTrue("A failed decode must not partially import sources", db.bookSources().all().isEmpty())

            legacy.writeText(
                """[{"bookSourceUrl":"retry-source","bookSourceName":"Recovered on retry","futureRetryField":{"keep":true}}]"""
            )
            val retried = catalog.all()

            assertTrue("A corrected legacy snapshot must be retryable", retried is app.badcat.engine.EngineResult.Success)
            assertTrue("The validated retry must be preserved before Room commit", preserved.exists())
            assertEquals(
                """[{"bookSourceUrl":"retry-source","bookSourceName":"Recovered on retry","futureRetryField":{"keep":true}}]""",
                preserved.readText(),
            )
            assertEquals("Recovered on retry", db.bookSources().get("retry-source")?.bookSourceName)
            assertTrue(db.bookSourceRaw().get("retry-source")?.rawJson.orEmpty().contains("futureRetryField"))
            assertNotNull("The marker is written only after the retry commits", db.migrationMarkers().get("legacy-book-source-catalog-v1"))
        } finally {
            legacy.delete()
            backup.delete()
            preserved.delete()
            db.close()
        }
    }

    @Test
    fun legacyMigrationRollsBackRowsAndMarkerWhenRoomCommitFailsThenRetries() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val interrupted = java.io.File(legacy.path + ".bak")
        val preserved = java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        val snapshot = """[{"bookSourceUrl":"injected-failure-source","bookSourceName":"Validated","futureCommitField":{"keep":true}}]"""
        try {
            legacy.delete()
            interrupted.delete()
            preserved.delete()
            legacy.writeText(snapshot)
            db.openHelper.writableDatabase.execSQL(
                """CREATE TRIGGER fail_legacy_source_insert
                    BEFORE INSERT ON book_sources
                    WHEN NEW.bookSourceUrl = 'injected-failure-source'
                    BEGIN SELECT RAISE(ABORT, 'injected migration failure'); END"""
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val failed = catalog.all()

            assertTrue("Injected Room write failure must surface as migration failure", failed is app.badcat.engine.EngineResult.Failure)
            assertTrue("Validated source generation must be preserved before Room transaction", preserved.exists())
            assertEquals(snapshot, preserved.readText())
            assertTrue("Room transaction failure must roll back all source rows", db.bookSources().all().isEmpty())
            assertTrue("Room transaction failure must not commit migration marker", db.migrationMarkers().get("legacy-book-source-catalog-v1") == null)

            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_legacy_source_insert")
            val retried = catalog.all()

            assertTrue("Migration must retry after the transactional failure is removed", retried is app.badcat.engine.EngineResult.Success)
            assertEquals("Validated", db.bookSources().get("injected-failure-source")?.bookSourceName)
            assertTrue(db.bookSourceRaw().get("injected-failure-source")?.rawJson.orEmpty().contains("futureCommitField"))
            val marker = db.migrationMarkers().get("legacy-book-source-catalog-v1")
            assertNotNull(marker)
            val expectedDigest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(snapshot.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            assertEquals(expectedDigest, marker!!.sha256)
            assertEquals(1, marker.importedCount)
        } finally {
            runCatching { db.openHelper.writableDatabase.execSQL("DROP TRIGGER IF EXISTS fail_legacy_source_insert") }
            legacy.delete()
            interrupted.delete()
            preserved.delete()
            db.close()
        }
    }

    @Test
    fun legacyMigrationValidatesTypedRawPairsBeforeCommittingMarker() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val interrupted = java.io.File(legacy.path + ".bak")
        val preserved = java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        val sourceId = "typed-raw-migration-guard"
        try {
            legacy.delete()
            interrupted.delete()
            preserved.delete()
            legacy.writeText(
                """[{"bookSourceUrl":"typed-raw-migration-guard","bookSourceName":"Validated"}]"""
            )
            db.openHelper.writableDatabase.execSQL(
                """CREATE TRIGGER corrupt_legacy_raw_after_insert
                    AFTER INSERT ON legado_book_source_raw
                    WHEN NEW.sourceId = 'typed-raw-migration-guard'
                    BEGIN
                        UPDATE legado_book_source_raw
                        SET rawJson = '{"bookSourceUrl":"wrong-migration-id","bookSourceName":"Tampered"}'
                        WHERE sourceId = NEW.sourceId;
                    END"""
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val failed = catalog.all()

            assertTrue("Typed/raw mismatch after migration write must fail the migration", failed is app.badcat.engine.EngineResult.Failure)
            assertEquals(0, db.bookSources().all().size)
            assertEquals(null, db.bookSourceRaw().get(sourceId))
            assertEquals(null, db.migrationMarkers().get("legacy-book-source-catalog-v1"))

            db.openHelper.writableDatabase.execSQL("DROP TRIGGER corrupt_legacy_raw_after_insert")
            val retried = catalog.all()

            assertTrue("A repaired migration must retry after typed/raw validation failure", retried is app.badcat.engine.EngineResult.Success)
            assertEquals("Validated", db.bookSources().get(sourceId)?.bookSourceName)
            assertNotNull(db.bookSourceRaw().get(sourceId))
            assertNotNull(db.migrationMarkers().get("legacy-book-source-catalog-v1"))
        } finally {
            runCatching { db.openHelper.writableDatabase.execSQL("DROP TRIGGER IF EXISTS corrupt_legacy_raw_after_insert") }
            legacy.delete()
            interrupted.delete()
            preserved.delete()
            db.close()
        }
    }

    @Test
    fun sourceImportRejectsReattachingOrphanedSearchBookChildren() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        try {
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            val search = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"orphan-import-search","origin":"orphan-import-source","originName":"Missing source","name":"Orphan result","author":"Author","tocUrl":"toc","futureOrphanSearch":{"keep":9}}"""
            )
            LegadoCoreModelStore(db).saveSearchBooks(listOf(search))
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            val result = LegadoRoomBookSourceCatalog(context, db).importJson(
                """{"bookSourceUrl":"orphan-import-source","bookSourceName":"New parent"}"""
            )

            assertTrue("Import must refuse to attach pre-existing orphan SearchBooks", result is app.badcat.engine.EngineResult.Failure)
            assertNull(db.bookSources().get("orphan-import-source"))
            assertNotNull(db.searchBooks().get(search.bookUrl))
            assertNotNull(db.searchBookRaw().get(search.bookUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun legacyMigrationRejectsReattachingOrphanedSearchBookChildren() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val backup = java.io.File(legacy.path + ".bak")
        val preserved = java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        try {
            legacy.delete()
            backup.delete()
            preserved.delete()
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            val search = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"orphan-migration-search","origin":"orphan-migration-source","originName":"Missing source","name":"Orphan result","author":"Author","tocUrl":"toc","futureOrphanSearch":{"keep":11}}"""
            )
            LegadoCoreModelStore(db).saveSearchBooks(listOf(search))
            sqlite.execSQL("PRAGMA foreign_keys = ON")
            legacy.writeText(
                """[{"bookSourceUrl":"orphan-migration-source","bookSourceName":"New migrated parent"}]"""
            )

            val result = LegadoRoomBookSourceCatalog(context, db).all()

            assertTrue("Migration must refuse to attach pre-existing orphan SearchBooks", result is app.badcat.engine.EngineResult.Failure)
            assertNull(db.bookSources().get("orphan-migration-source"))
            assertNotNull(db.searchBooks().get(search.bookUrl))
            assertNotNull(db.searchBookRaw().get(search.bookUrl))
            assertNull(db.migrationMarkers().get("legacy-book-source-catalog-v1"))
        } finally {
            legacy.delete()
            backup.delete()
            preserved.delete()
            db.close()
        }
    }

    @Test
    fun legacyMigrationRejectsRawOnlyBookSourceIdentityWithoutOverwritingIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val backup = java.io.File(legacy.path + ".bak")
        val preserved = java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        val sqlite = db.openHelper.writableDatabase
        val orphanJson = """{"bookSourceUrl":"raw-only-migration-source","bookSourceName":"Preserve me","futureOrphan":{"keep":17}}"""
        try {
            legacy.delete()
            backup.delete()
            preserved.delete()
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity("raw-only-migration-source", orphanJson))
            )
            legacy.writeText(
                """[{"bookSourceUrl":"raw-only-migration-source","bookSourceName":"Incoming migration"}]"""
            )

            val result = LegadoRoomBookSourceCatalog(context, db).all()

            assertTrue("Migration must reject a raw-only source identity", result is app.badcat.engine.EngineResult.Failure)
            assertNull("Migration must not silently recreate the missing typed parent", db.bookSources().get("raw-only-migration-source"))
            assertEquals("Migration must preserve the original orphan snapshot", orphanJson, db.bookSourceRaw().get("raw-only-migration-source")?.rawJson)
            assertNull("Failed migration must not commit its marker", db.migrationMarkers().get("legacy-book-source-catalog-v1"))
        } finally {
            legacy.delete()
            backup.delete()
            preserved.delete()
            db.close()
        }
    }

    @Test
    fun legacyMigrationRecoversAtomicFileBackupWhenBaseFileIsMissing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val legacy = java.io.File(context.filesDir, "legado-book-sources.json")
        val interruptedBackup = java.io.File(legacy.path + ".bak")
        try {
            legacy.delete()
            interruptedBackup.writeText(
                """[{"bookSourceUrl":"atomic-recovery","bookSourceName":"Recovered","enabled":true,"futureMigrationField":{"keep":7}}]"""
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val result = catalog.all()

            assertTrue("Migration must recover the last AtomicFile backup", result is app.badcat.engine.EngineResult.Success)
            assertEquals("Recovered", db.bookSources().get("atomic-recovery")?.bookSourceName)
            val raw = db.bookSourceRaw().get("atomic-recovery")?.rawJson.orEmpty()
            assertTrue("Migration must retain unknown source fields", raw.contains("futureMigrationField"))
            assertTrue("AtomicFile.openRead should restore the committed base generation", legacy.exists())
            assertNotNull(db.migrationMarkers().get("legacy-book-source-catalog-v1"))
        } finally {
            legacy.delete()
            interruptedBackup.delete()
            java.io.File(context.filesDir, "legado-book-sources.json.pre-room.bak").delete()
            db.close()
        }
    }

    @Test
    fun duplicateBookSourceImportKeepsUnknownFieldsFromEarlierSnapshots() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val imported = catalog.importJson(
                """[
                    {"bookSourceUrl":"duplicate-import-source","bookSourceName":"First","searchUrl":"https://example.invalid/first","futureFromFirst":{"keep":1}},
                    {"bookSourceUrl":"duplicate-import-source","bookSourceName":"Last","searchUrl":"https://example.invalid/last","futureFromLast":{"keep":2}}
                ]"""
            )

            assertTrue(imported is app.badcat.engine.EngineResult.Success)
            assertEquals("Last", db.bookSources().get("duplicate-import-source")?.bookSourceName)
            assertEquals("https://example.invalid/last", db.bookSources().get("duplicate-import-source")?.searchUrl)
            val raw = JsonParser.parseString(
                db.bookSourceRaw().get("duplicate-import-source")!!.rawJson
            ).asJsonObject
            assertEquals("Last", raw.get("bookSourceName").asString)
            assertEquals("https://example.invalid/last", raw.get("searchUrl").asString)
            assertEquals(
                1,
                raw.getAsJsonObject("futureFromFirst").get("keep").asInt,
            )
            assertEquals(
                2,
                raw.getAsJsonObject("futureFromLast").get("keep").asInt,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun bookSourceStatusUpdatePreservesCurrentMetadataAndFutureFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val imported = catalog.importJson(
                """[{"bookSourceUrl":"status-atomic-source","bookSourceName":"Current Name","searchUrl":"https://example.invalid/search","enabled":true,"futureStatusField":{"keep":"latest"}}]"""
            )
            assertTrue(imported is app.badcat.engine.EngineResult.Success)

            val updated = catalog.setEnabled("status-atomic-source", false)

            assertTrue(updated is app.badcat.engine.EngineResult.Success)
            val entity = db.bookSources().get("status-atomic-source")!!
            assertEquals("Current Name", entity.bookSourceName)
            assertEquals("https://example.invalid/search", entity.searchUrl)
            assertEquals(false, entity.enabled)
            val raw = JsonParser.parseString(
                db.bookSourceRaw().get("status-atomic-source")!!.rawJson
            ).asJsonObject
            assertEquals("Current Name", raw.get("bookSourceName").asString)
            assertEquals("https://example.invalid/search", raw.get("searchUrl").asString)
            assertEquals(false, raw.get("enabled").asBoolean)
            assertEquals(
                "latest",
                raw.getAsJsonObject("futureStatusField").get("keep").asString,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun bookSourceLifecycleRejectsMissingRawBeforeStatusChangeOrRemoval() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"lifecycle-missing-raw","bookSourceName":"Original","enabled":true}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val status = catalog.setEnabled(source.bookSourceUrl, false)
            val removal = catalog.remove(source.bookSourceUrl)

            assertTrue("Status change must reject a missing raw extension", status is app.badcat.engine.EngineResult.Failure)
            assertTrue("Removal must reject a missing raw extension", removal is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get(source.bookSourceUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun bookSourceLifecycleRejectsRawIdentityAndEnabledStateDivergence() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"lifecycle-identity","bookSourceName":"Original","enabled":true}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(
                    source.bookSourceUrl,
                    """{"bookSourceUrl":"different-source","bookSourceName":"Original","enabled":true}"""
                ))
            )
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            assertTrue(catalog.setEnabled(source.bookSourceUrl, false) is app.badcat.engine.EngineResult.Failure)
            assertTrue(catalog.remove(source.bookSourceUrl) is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get(source.bookSourceUrl))

            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(
                    source.bookSourceUrl,
                    """{"bookSourceUrl":"lifecycle-identity","bookSourceName":"Original","enabled":false}"""
                ))
            )
            assertTrue("Typed/raw enabled mismatch must reject status changes", catalog.setEnabled(source.bookSourceUrl, false) is app.badcat.engine.EngineResult.Failure)
            assertTrue("Typed/raw enabled mismatch must reject removal", catalog.remove(source.bookSourceUrl) is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get(source.bookSourceUrl))

            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(
                    source.bookSourceUrl,
                    """{"bookSourceUrl":"lifecycle-identity","bookSourceName":"Different","enabled":true}"""
                ))
            )
            assertTrue("Catalog reads must reject known-column divergence", catalog.all() is app.badcat.engine.EngineResult.Failure)
            assertTrue("Catalog imports must reject known-column divergence", catalog.importJson(
                """[{"bookSourceUrl":"lifecycle-identity","bookSourceName":"Replacement"}]"""
            ) is app.badcat.engine.EngineResult.Failure)
            assertTrue("Catalog exports must reject known-column divergence", catalog.exportJson() is app.badcat.engine.EngineResult.Failure)
            assertTrue("Status changes must reject known-column divergence", catalog.setEnabled(source.bookSourceUrl, false) is app.badcat.engine.EngineResult.Failure)
            assertTrue("Removal must reject known-column divergence", catalog.remove(source.bookSourceUrl) is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get(source.bookSourceUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun sourceRemovalValidatesAllSearchBookRawRowsBeforeCascade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"source-cascade-guard","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )
            val first = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"source-cascade-a","origin":"source-cascade-guard","originName":"Source","name":"A","author":"Author","tocUrl":"toc","futureA":{"keep":true}}"""
            )
            val second = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"source-cascade-b","origin":"source-cascade-guard","originName":"Source","name":"B","author":"Author","tocUrl":"toc","futureB":{"keep":true}}"""
            )
            val store = LegadoCoreModelStore(db)
            store.saveSearchBooks(listOf(first, second))
            val firstRaw = db.searchBookRaw().get(first.bookUrl)!!.rawJson

            val catalog = LegadoRoomBookSourceCatalog(context, db)
            db.searchBookRaw().delete(first.bookUrl)
            val missingFailure = catalog.remove(source.bookSourceUrl)
            assertTrue("Missing dependent raw must block source removal", missingFailure is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get(source.bookSourceUrl))
            assertNotNull(db.searchBooks().get(first.bookUrl))
            assertNotNull(db.searchBooks().get(second.bookUrl))

            db.searchBookRaw().insertAll(listOf(LegadoSearchBookRawEntity(first.bookUrl, firstRaw)))
            val secondEntity = db.searchBooks().get(second.bookUrl)!!
            db.searchBooks().update(secondEntity.copy(name = "Typed-only divergence"))
            val mismatchFailure = catalog.remove(source.bookSourceUrl)
            assertTrue("Dependent typed/raw mismatch must block source removal", mismatchFailure is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get(source.bookSourceUrl))
            assertNotNull(db.searchBookRaw().get(first.bookUrl))
            assertNotNull(db.searchBookRaw().get(second.bookUrl))

            db.searchBooks().update(LegadoRoomEntityMapper.searchBook(second))
            val removed = catalog.remove(source.bookSourceUrl)
            assertTrue(removed is app.badcat.engine.EngineResult.Success)
            assertEquals(true, (removed as app.badcat.engine.EngineResult.Success).value)
            assertEquals(null, db.bookSources().get(source.bookSourceUrl))
            assertEquals(null, db.searchBooks().get(first.bookUrl))
            assertEquals(null, db.searchBooks().get(second.bookUrl))
            assertEquals(null, db.searchBookRaw().get(first.bookUrl))
            assertEquals(null, db.searchBookRaw().get(second.bookUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun modelStoresRejectTypedAndRawKnownFieldDivergence() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"typed-raw-source","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson)))

            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"typed-raw-book","origin":"typed-raw-source","name":"Novel","author":"A","tocUrl":"toc"}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"typed-raw-chapter","bookUrl":"typed-raw-book","title":"Chapter","index":0}"""
            )
            val search = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"typed-raw-search","origin":"typed-raw-source","originName":"Source","name":"Search","author":"A","tocUrl":"search-toc"}"""
            )
            store.replaceBookAndChapters(book, listOf(chapter))
            store.saveSearchBooks(listOf(search))

            val bookEntity = db.books().get(book.bookUrl)!!
            db.books().update(bookEntity.copy(name = "Typed-only book change"))
            assertTrue("Book reads must reject typed/raw divergence", runCatching { store.book(book.bookUrl) }.isFailure)
            assertTrue("Book updates must reject typed/raw divergence", runCatching {
                store.saveBook(book.copy(name = "Updated", rawJson = ""))
            }.isFailure)
            db.books().update(LegadoRoomEntityMapper.book(book))

            val chapterEntity = db.chapters().byBook(book.bookUrl).single()
            db.chapters().insertAll(listOf(chapterEntity.copy(title = "Typed-only chapter change")))
            assertTrue("Chapter reads must reject typed/raw divergence", runCatching {
                store.chapters(book.bookUrl)
            }.isFailure)
            assertTrue("TOC replacement must reject typed/raw divergence", runCatching {
                store.replaceBookAndChapters(book, listOf(chapter.copy(title = "Updated", rawJson = "")))
            }.isFailure)
            db.chapters().update(LegadoRoomEntityMapper.chapter(chapter))

            val searchEntity = db.searchBooks().get(search.bookUrl)!!
            db.searchBooks().insertAll(listOf(searchEntity.copy(name = "Typed-only search change")))
            assertTrue("Search result reads must reject typed/raw divergence", runCatching {
                store.searchBooks(source.bookSourceUrl)
            }.isFailure)
            assertTrue("Search result updates must reject typed/raw divergence", runCatching {
                store.saveSearchBooks(listOf(search.copy(name = "Updated", rawJson = "")))
            }.isFailure)
        } finally {
            db.close()
        }
    }

    @Test
    fun mismatchedRawJsonIdentitiesRejectAllFourModelProjectionsAndUpdates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"identity-source","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson)))
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )

            val store = LegadoCoreModelStore(db)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"identity-book","origin":"identity-source","name":"Novel","author":"A"}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"identity-chapter","bookUrl":"identity-book","title":"Chapter","index":0}"""
            )
            val search = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"identity-search","origin":"identity-source","originName":"Source","name":"Search","author":"A","tocUrl":"toc"}"""
            )
            store.replaceBookAndChapters(book, listOf(chapter))
            store.saveSearchBooks(listOf(search))

            db.bookRaw().insert(
                LegadoBookRawEntity(book.bookUrl, """{"bookUrl":"some-other-book","name":"Novel","author":"A"}""")
            )
            db.chapterRaw().insertAll(
                listOf(LegadoBookChapterRawEntity(
                    chapter.url, chapter.bookUrl,
                    """{"url":"some-other-chapter","bookUrl":"identity-book","title":"Chapter","index":0}"""
                ))
            )
            db.searchBookRaw().insertAll(
                listOf(LegadoSearchBookRawEntity(
                    search.bookUrl,
                    """{"bookUrl":"some-other-search","origin":"identity-source","name":"Search","author":"A","tocUrl":"toc"}"""
                ))
            )
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(
                    source.bookSourceUrl,
                    """{"bookSourceUrl":"some-other-source","bookSourceName":"Source"}"""
                ))
            )

            assertTrue(runCatching { store.book(book.bookUrl) }.isFailure)
            assertTrue(runCatching { store.saveBook(book.copy(name = "Updated", rawJson = "")) }.isFailure)
            assertTrue(runCatching { store.chapters(book.bookUrl) }.isFailure)
            assertTrue(runCatching {
                store.replaceBookAndChapters(book, listOf(chapter.copy(title = "Updated", rawJson = "")))
            }.isFailure)
            assertTrue(runCatching { store.searchBooks(source.bookSourceUrl) }.isFailure)
            assertTrue(runCatching { store.saveSearchBooks(listOf(search.copy(name = "Updated", rawJson = ""))) }.isFailure)

            val catalog = LegadoRoomBookSourceCatalog(context, db)
            assertTrue(catalog.all() is app.badcat.engine.EngineResult.Failure)
            assertTrue(
                catalog.importJson(
                    """[{"bookSourceUrl":"identity-source","bookSourceName":"Updated"}]"""
                ) is app.badcat.engine.EngineResult.Failure
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun expiringSearchBooksAlsoRemovesTheirRawJsonExtensions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"source-expiry","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(listOf(LegadoBookSourceRawEntity("source-expiry", source.rawJson)))
            val store = LegadoCoreModelStore(db)
            val expired = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"expired-search","origin":"source-expiry","originName":"Source","name":"Old","author":"A","tocUrl":"toc","time":1,"future":true}"""
            )
            val current = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"current-search","origin":"source-expiry","originName":"Source","name":"New","author":"B","tocUrl":"toc","time":10}"""
            )
            store.saveSearchBooks(listOf(expired, current))

            assertEquals(1, store.clearExpiredSearchBooks(5))
            assertEquals(null, db.searchBookRaw().get("expired-search"))
            assertEquals("current-search", store.searchBooks("source-expiry").single().bookUrl)
        } finally {
            db.close()
        }
    }

    @Test
    fun expiredSearchCleanupValidatesEveryRawSnapshotBeforeCascade() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"expiry-guard-source","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            val first = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"expiry-guard-a","origin":"expiry-guard-source","originName":"Source","name":"A","author":"Author","tocUrl":"toc","time":1,"futureA":{"keep":true}}"""
            )
            val second = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"expiry-guard-b","origin":"expiry-guard-source","originName":"Source","name":"B","author":"Author","tocUrl":"toc","time":2,"futureB":{"keep":true}}"""
            )
            val store = LegadoCoreModelStore(db)
            store.saveSearchBooks(listOf(first, second))

            val firstRaw = db.searchBookRaw().get(first.bookUrl)!!.rawJson
            val secondRaw = db.searchBookRaw().get(second.bookUrl)!!.rawJson
            db.searchBookRaw().delete(first.bookUrl)
            val missingFailure = runCatching { store.clearExpiredSearchBooks(10) }
            assertTrue("Missing raw extension must block expiry cascade", missingFailure.isFailure)
            assertNotNull(db.searchBooks().get(first.bookUrl))
            assertNotNull(db.searchBooks().get(second.bookUrl))
            assertNotNull(db.searchBookRaw().get(second.bookUrl))

            db.searchBookRaw().insertAll(listOf(LegadoSearchBookRawEntity(first.bookUrl, firstRaw)))
            val secondEntity = db.searchBooks().get(second.bookUrl)!!
            db.searchBooks().update(secondEntity.copy(name = "Typed-only divergence"))
            val mismatchFailure = runCatching { store.clearExpiredSearchBooks(10) }
            assertTrue("Typed/raw mismatch must block expiry cascade", mismatchFailure.isFailure)
            assertNotNull(db.searchBooks().get(first.bookUrl))
            assertNotNull(db.searchBooks().get(second.bookUrl))
            assertNotNull(db.searchBookRaw().get(first.bookUrl))
            assertNotNull(db.searchBookRaw().get(second.bookUrl))

            db.searchBooks().update(LegadoRoomEntityMapper.searchBook(second))
            assertEquals(2, store.clearExpiredSearchBooks(10))
            assertEquals(null, db.searchBooks().get(first.bookUrl))
            assertEquals(null, db.searchBooks().get(second.bookUrl))
            assertEquals(null, db.searchBookRaw().get(first.bookUrl))
            assertEquals(null, db.searchBookRaw().get(second.bookUrl))
        } finally {
            db.close()
        }
    }

    @Test
    fun expiredSearchCleanupRejectsRawOnlyOrphanOutsideTypedExpiryRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        try {
            val source = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"expiry-orphan-source","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            val expired = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"expiry-orphan-expired","origin":"expiry-orphan-source","originName":"Source","name":"Old","author":"A","tocUrl":"toc","time":1}"""
            )
            val store = LegadoCoreModelStore(db)
            store.saveSearchBooks(listOf(expired))

            // A raw-only row has no typed timestamp and therefore cannot appear
            // in olderThan(). It must nevertheless block a destructive cleanup.
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.searchBookRaw().insertAll(
                listOf(
                    LegadoSearchBookRawEntity(
                        "expiry-orphan-raw-only",
                        """{"bookUrl":"expiry-orphan-raw-only","origin":"expiry-orphan-source","name":"Orphan"}""",
                    )
                )
            )
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            val failure = runCatching { store.clearExpiredSearchBooks(5) }
            assertTrue("Raw-only SearchBook identity must block expiry cleanup", failure.isFailure)
            assertNotNull("Expired typed row must remain after the rejected cleanup", db.searchBooks().get(expired.bookUrl))
            assertNotNull("Raw-only orphan must remain available for repair", db.searchBookRaw().get("expiry-orphan-raw-only"))
        } finally {
            sqlite.execSQL("DELETE FROM legado_search_book_raw WHERE bookUrl = 'expiry-orphan-raw-only'")
            sqlite.execSQL("PRAGMA foreign_keys = ON")
            db.close()
        }
    }

    @Test
    fun failedBookAndChapterReplacementRollsBackParentAndRawRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"atomic-book","name":"Original","author":"Author","future":"keep"}"""
            )
            val originalChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"atomic-chapter","bookUrl":"atomic-book","title":"Original chapter","index":0,"futureChapter":"keep"}"""
            )
            store.replaceBookAndChapters(original, listOf(originalChapter))

            val replacement = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"atomic-book","name":"Replacement","author":"Author"}"""
            )
            val duplicateIndexChapters = listOf(
                app.badcat.engine.LegadoUpstreamModelJson.decodeBookChapter(
                    """{"url":"new-chapter-a","bookUrl":"atomic-book","title":"A","index":0}"""
                ),
                app.badcat.engine.LegadoUpstreamModelJson.decodeBookChapter(
                    """{"url":"new-chapter-b","bookUrl":"atomic-book","title":"B","index":0}"""
                ),
            )
            val failure = runCatching {
                store.replaceBookAndChapters(replacement, duplicateIndexChapters)
            }
            assertTrue("Duplicate chapter indices must violate the pinned unique index", failure.isFailure)

            val restoredBook = store.book("atomic-book")
            assertNotNull(restoredBook)
            assertEquals("Original", restoredBook!!.name)
            assertTrue(
                JsonParser.parseString(
                    LegadoUpstreamModelJson.encodeLossless(restoredBook.rawJson, restoredBook)
                ).asJsonObject.get("future").asString == "keep"
            )
            val restoredChapters = store.chapters("atomic-book")
            assertEquals(1, restoredChapters.size)
            assertEquals("Original chapter", restoredChapters.single().title)
            val restoredChapterWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(restoredChapters.single().rawJson, restoredChapters.single())
            ).asJsonObject
            assertEquals("keep", restoredChapterWire.get("futureChapter").asString)
        } finally {
            db.close()
        }
    }


    @Test
    fun bookChapterAndSearchFutureFieldsSurviveDatabaseCloseAndReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "legado-core-reopen-contract-test.db"
        context.deleteDatabase(databaseName)
        try {
            val first = Room.databaseBuilder(context, LegadoCoreDatabase::class.java, databaseName)
                .allowMainThreadQueries()
                .build()
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"reopen-source","bookSourceName":"Source","futureSource":{"id":9}}"""
            )
            first.withTransaction {
                first.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
                first.bookSourceRaw().insertAll(
                    listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
                )
            }
            val store = LegadoCoreModelStore(first)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"reopen-book","origin":"reopen-source","name":"Novel","author":"Author","futureBook":{"value":"book"}}"""
            )
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"reopen-chapter","bookUrl":"reopen-book","title":"Chapter","index":0,"futureChapter":{"value":"chapter"}}"""
            )
            store.replaceBookAndChapters(book, listOf(chapter))
            store.saveSearchBooks(
                listOf(
                    LegadoUpstreamModelJson.decodeSearchBook(
                        """{"bookUrl":"reopen-search","origin":"reopen-source","originName":"Source","name":"Search","author":"Author","tocUrl":"toc","futureSearch":{"value":"search"}}"""
                    )
                )
            )
            first.close()

            val reopened = Room.databaseBuilder(context, LegadoCoreDatabase::class.java, databaseName)
                .allowMainThreadQueries()
                .build()
            try {
                val reopenedStore = LegadoCoreModelStore(reopened)
                val loadedBook = reopenedStore.book("reopen-book")!!
                val loadedChapter = reopenedStore.chapters("reopen-book").single()
                val loadedSearch = reopenedStore.searchBooks("reopen-source").single()
                val loadedSource = reopened.bookSourceRaw().get("reopen-source")!!.rawJson

                assertEquals(
                    "book",
                    JsonParser.parseString(
                        LegadoUpstreamModelJson.encodeLossless(loadedBook.rawJson, loadedBook)
                    ).asJsonObject.getAsJsonObject("futureBook").get("value").asString,
                )
                assertEquals(
                    "chapter",
                    JsonParser.parseString(
                        LegadoUpstreamModelJson.encodeLossless(loadedChapter.rawJson, loadedChapter)
                    ).asJsonObject.getAsJsonObject("futureChapter").get("value").asString,
                )
                assertEquals(
                    "search",
                    JsonParser.parseString(
                        LegadoUpstreamModelJson.encodeLossless(loadedSearch.rawJson, loadedSearch)
                    ).asJsonObject.getAsJsonObject("futureSearch").get("value").asString,
                )
                assertEquals(
                    9,
                    JsonParser.parseString(loadedSource).asJsonObject
                        .getAsJsonObject("futureSource").get("id").asInt,
                )
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }



    @Test
    fun singleSearchBookReadReturnsLosslessModelAndNullWhenAbsent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"single-search-source","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            store.saveSearchBooks(
                listOf(
                    LegadoUpstreamModelJson.decodeSearchBook(
                        """{"bookUrl":"single-search-result","origin":"single-search-source","originName":"Source","name":"Novel","author":"Author","tocUrl":"toc","futureSearch":{"revision":31}}"""
                    )
                )
            )

            val loaded = store.searchBook("single-search-result")
            assertNotNull(loaded)
            assertEquals("Novel", loaded!!.name)
            val wire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
            ).asJsonObject
            assertEquals(31, wire.getAsJsonObject("futureSearch").get("revision").asInt)
            assertNull(store.searchBook("missing-search-result"))
        } finally {
            db.close()
        }
    }

    @Test
    fun refreshingChapterAndSearchSnapshotsPreservesPreviouslyUnknownFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"snapshot-source","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )

            val book = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"snapshot-chain-book","name":"Novel","author":"Author"}"""
            )
            val oldChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"snapshot-chapter","bookUrl":"snapshot-chain-book","title":"Old title","index":0,"futureChapter":{"keep":true}}"""
            )
            store.replaceBookAndChapters(book, listOf(oldChapter))

            val refreshedChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"snapshot-chapter","bookUrl":"snapshot-chain-book","title":"New title","index":0}"""
            )
            store.replaceBookAndChapters(book, listOf(refreshedChapter))
            val loadedChapter = store.chapters("snapshot-chain-book").single()
            assertEquals("New title", loadedChapter.title)
            val chapterWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loadedChapter.rawJson, loadedChapter)
            ).asJsonObject
            assertTrue(chapterWire.getAsJsonObject("futureChapter").get("keep").asBoolean)

            val oldSearch = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"snapshot-search","origin":"snapshot-source","originName":"Source","name":"Old result","author":"Author","tocUrl":"toc","futureSearch":{"keep":9}}"""
            )
            store.saveSearchBooks(listOf(oldSearch))
            val refreshedSearch = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"snapshot-search","origin":"snapshot-source","originName":"Source","name":"New result","author":"Author","tocUrl":"toc-2"}"""
            )
            store.saveSearchBooks(listOf(refreshedSearch))
            val loadedSearch = store.searchBooks("snapshot-source").single()
            assertEquals("New result", loadedSearch.name)
            assertEquals("toc-2", loadedSearch.tocUrl)
            val searchWire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loadedSearch.rawJson, loadedSearch)
            ).asJsonObject
            assertEquals(9, searchWire.getAsJsonObject("futureSearch").get("keep").asInt)
        } finally {
            db.close()
        }
    }

    @Test
    fun replacingBookSnapshotKeepsPreviouslyUnknownTopLevelAndNestedFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"snapshot-book","name":"Original","author":"Author","futureBook":{"keep":true},"readConfig":{"reverseToc":false,"futureConfig":{"keep":"yes"}}}"""
            )
            store.saveBook(original)

            val replacement = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"snapshot-book","name":"Replacement","author":"Author","readConfig":{"reverseToc":true}}"""
            )
            store.saveBook(replacement)

            val omittedConfigReplacement = LegadoUpstreamModelJson.decodeBook(
                """{"bookUrl":"snapshot-book","name":"Final snapshot","author":"Author"}"""
            )
            store.saveBook(omittedConfigReplacement)

            val loaded = store.book("snapshot-book")!!
            val wire = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
            ).asJsonObject
            assertEquals("Final snapshot", wire.get("name").asString)
            assertTrue(wire.getAsJsonObject("futureBook").get("keep").asBoolean)
            assertEquals("yes", wire.getAsJsonObject("readConfig")
                .getAsJsonObject("futureConfig").get("keep").asString)
            assertEquals(true, wire.getAsJsonObject("readConfig").get("reverseToc").asBoolean)
        } finally {
            db.close()
        }
    }

    @Test
    fun nestedTransientRawJsonDoesNotBreakRoomValidationAndParentSnapshotsStayLossless() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val sourceJson = """{
                "bookSourceUrl":"nested-raw-source",
                "bookSourceName":"Nested source",
                "ruleSearch":{"bookList":"li.book","futureRule":{"keep":"source-rule"}},
                "futureSource":{"keep":"source-root"}
            }"""
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(sourceJson)
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            db.migrationMarkers().insert(
                LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 0, 0L)
            )

            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val catalogRead = catalog.all()
            assertTrue(
                "Nested rule converter rawJson must not be mistaken for typed-column divergence",
                catalogRead is app.badcat.engine.EngineResult.Success,
            )
            val sourceExport = catalog.exportJson()
            assertTrue(sourceExport is app.badcat.engine.EngineResult.Success)
            val exportedSource = JsonParser.parseString(
                (sourceExport as app.badcat.engine.EngineResult.Success).value
            ).asJsonArray.single().asJsonObject
            assertEquals(
                "source-rule",
                exportedSource.getAsJsonObject("ruleSearch")
                    .getAsJsonObject("futureRule").get("keep").asString,
            )
            assertEquals(
                "source-root",
                exportedSource.getAsJsonObject("futureSource").get("keep").asString,
            )
            assertTrue(catalog.setEnabled(source.bookSourceUrl, false) is app.badcat.engine.EngineResult.Success)
            assertTrue(catalog.exportJson() is app.badcat.engine.EngineResult.Success)

            val store = LegadoCoreModelStore(db)
            val originalBook = LegadoUpstreamModelJson.decodeBook(
                """{
                    "bookUrl":"nested-raw-book",
                    "name":"Nested novel",
                    "author":"Author",
                    "readConfig":{
                        "reverseToc":false,
                        "paragraphAnchor":{
                            "chapterUrl":"chapter-a",
                            "itemId":"paragraph-a",
                            "chapterPosition":17,
                            "futureAnchor":{"keep":"anchor-value"}
                        },
                        "futureReadConfig":{"keep":"config-value"}
                    },
                    "futureBook":{"keep":"book-value"}
                }"""
            )
            store.saveBook(originalBook)
            val loaded = store.book(originalBook.bookUrl)!!
            val changed = loaded.copy(
                name = "Edited nested novel",
                readConfig = loaded.readConfig!!.copy(
                    reverseToc = true,
                    paragraphAnchor = loaded.readConfig!!.paragraphAnchor!!.copy(chapterPosition = 18),
                ),
                rawJson = "",
            )
            store.saveBook(changed)

            val reloaded = store.book(originalBook.bookUrl)!!
            assertEquals("Edited nested novel", reloaded.name)
            assertEquals(true, reloaded.readConfig!!.reverseToc)
            assertEquals(18, reloaded.readConfig!!.paragraphAnchor!!.chapterPosition)
            val exportedBook = JsonParser.parseString(
                LegadoUpstreamModelJson.encodeLossless(reloaded.rawJson, reloaded)
            ).asJsonObject
            val readConfig = exportedBook.getAsJsonObject("readConfig")
            assertEquals(
                "config-value",
                readConfig.getAsJsonObject("futureReadConfig").get("keep").asString,
            )
            assertEquals(
                "anchor-value",
                readConfig.getAsJsonObject("paragraphAnchor")
                    .getAsJsonObject("futureAnchor").get("keep").asString,
            )
            assertEquals("book-value", exportedBook.getAsJsonObject("futureBook").get("keep").asString)
        } finally {
            db.close()
        }
    }


    @Test
    fun nestedReadConfigAndRuleFutureFieldsSurviveFileDatabaseReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "legado-core-nested-reopen-test.db"
        context.deleteDatabase(databaseName)
        try {
            val first = Room.databaseBuilder(context, LegadoCoreDatabase::class.java, databaseName)
                .allowMainThreadQueries()
                .build()
            val sourceJson = """{
                "bookSourceUrl":"nested-reopen-source",
                "bookSourceName":"Nested source",
                "ruleSearch":{"bookList":"li.book","futureRule":{"version":4}},
                "futureSource":{"version":5}
            }"""
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(sourceJson)
            first.withTransaction {
                first.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
                first.bookSourceRaw().insertAll(
                    listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
                )
                first.migrationMarkers().insert(
                    LegadoMigrationMarkerEntity("legacy-book-source-catalog-v1", "test", 1, 0L)
                )
            }
            val store = LegadoCoreModelStore(first)
            val book = LegadoUpstreamModelJson.decodeBook(
                """{
                    "bookUrl":"nested-reopen-book",
                    "name":"Nested novel",
                    "author":"Author",
                    "readConfig":{
                        "reverseToc":false,
                        "paragraphAnchor":{
                            "chapterUrl":"chapter-1",
                            "itemId":"paragraph-1",
                            "chapterPosition":6,
                            "futureAnchor":{"version":7}
                        },
                        "futureConfig":{"version":8}
                    }
                }"""
            )
            store.saveBook(book)
            first.close()

            val reopened = Room.databaseBuilder(context, LegadoCoreDatabase::class.java, databaseName)
                .allowMainThreadQueries()
                .build()
            try {
                val reopenedStore = LegadoCoreModelStore(reopened)
                val loaded = reopenedStore.book(book.bookUrl)!!
                val wire = JsonParser.parseString(
                    LegadoUpstreamModelJson.encodeLossless(loaded.rawJson, loaded)
                ).asJsonObject
                val config = wire.getAsJsonObject("readConfig")
                assertEquals(6, config.getAsJsonObject("paragraphAnchor").get("chapterPosition").asInt)
                assertEquals(
                    7,
                    config.getAsJsonObject("paragraphAnchor")
                        .getAsJsonObject("futureAnchor").get("version").asInt,
                )
                assertEquals(8, config.getAsJsonObject("futureConfig").get("version").asInt)

                val catalog = LegadoRoomBookSourceCatalog(context, reopened)
                assertTrue(catalog.all() is app.badcat.engine.EngineResult.Success)
                val sourceExport = catalog.exportJson()
                assertTrue(sourceExport is app.badcat.engine.EngineResult.Success)
                val sourceWire = JsonParser.parseString(
                    (sourceExport as app.badcat.engine.EngineResult.Success).value
                ).asJsonArray.single().asJsonObject
                assertEquals(
                    4,
                    sourceWire.getAsJsonObject("ruleSearch")
                        .getAsJsonObject("futureRule").get("version").asInt,
                )
                assertEquals(5, sourceWire.getAsJsonObject("futureSource").get("version").asInt)
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }


    @Test
    fun omittedDynamicModelDefaultsRemainStableAndDoNotRewriteWireJson() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"dynamic-default-source","bookSourceName":"Source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )

            val store = LegadoCoreModelStore(db)
            val bookJson = """{"bookUrl":"dynamic-default-book","name":"Novel","author":"Author"}"""
            val book = LegadoUpstreamModelJson.decodeBook(bookJson)
            store.saveBook(book)
            val loadedBook = store.book(book.bookUrl)!!
            assertEquals(book.latestChapterTime, loadedBook.latestChapterTime)
            assertEquals(book.lastCheckTime, loadedBook.lastCheckTime)
            assertEquals(book.durChapterTime, loadedBook.durChapterTime)
            val exportedBooksJson = store.exportBooksJson()
            assertEquals(bookJson, exportedBooksJson.removePrefix("[").removeSuffix("]"))
            val exportedBook = JsonParser.parseString(exportedBooksJson).asJsonArray
                .single().asJsonObject
            assertFalse(exportedBook.has("latestChapterTime"))
            assertFalse(exportedBook.has("lastCheckTime"))
            assertFalse(exportedBook.has("durChapterTime"))

            val searchJson = """{"bookUrl":"dynamic-default-search","origin":"dynamic-default-source","originName":"Source","name":"Search result"}"""
            val search = LegadoUpstreamModelJson.decodeSearchBook(searchJson)
            store.saveSearchBooks(listOf(search))
            val loadedSearch = store.searchBook(search.bookUrl)!!
            assertEquals(search.time, loadedSearch.time)
            val exportedSearchJson = store.exportSearchBooksJson(source.bookSourceUrl)
            assertEquals(searchJson, exportedSearchJson.removePrefix("[").removeSuffix("]"))
            val exportedSearch = JsonParser.parseString(exportedSearchJson)
                .asJsonArray.single().asJsonObject
            assertFalse(exportedSearch.has("time"))
        } finally {
            db.close()
        }
    }

    @Test
    fun legacyStringEncodedRuleSurvivesRoomReadEditAndBookSourceExport() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val legacyRule = """ { "bookList" : "li.old", "futureRule" : {"revision":9} } """
            val sourceJson = com.google.gson.Gson().toJsonTree(
                mapOf(
                    "bookSourceUrl" to "legacy-rule-room-source",
                    "bookSourceName" to "Legacy rule source",
                    "ruleSearch" to legacyRule,
                    "futureSource" to mapOf("revision" to 10),
                )
            ).toString()
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(sourceJson)
            assertEquals(legacyRule, source.ruleSearch?.rawJson)

            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val loaded = catalog.all()
            assertTrue(loaded is app.badcat.engine.EngineResult.Success)
            val before = catalog.exportJson()
            assertTrue(before is app.badcat.engine.EngineResult.Success)

            val replacement = """{
                "bookSourceUrl":"legacy-rule-room-source",
                "bookSourceName":"Legacy rule source",
                "ruleSearch":{"bookList":"li.updated"}
            }"""
            val imported = catalog.importJson(replacement)
            assertTrue(imported is app.badcat.engine.EngineResult.Success)
            val after = catalog.exportJson()
            assertTrue(after is app.badcat.engine.EngineResult.Success)
            val exported = JsonParser.parseString(
                (after as app.badcat.engine.EngineResult.Success).value
            ).asJsonArray.single().asJsonObject
            assertEquals(
                "li.updated",
                exported.getAsJsonObject("ruleSearch").get("bookList").asString,
            )
            assertEquals(
                9,
                exported.getAsJsonObject("ruleSearch")
                    .getAsJsonObject("futureRule").get("revision").asInt,
            )
            assertEquals(
                10,
                exported.getAsJsonObject("futureSource")
                    .get("revision").asInt,
            )
        } finally {
            db.close()
        }
    }


    @Test
    fun searchBookBatchFailureRollsBackEarlierTypedAndRawUpdates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"source-rollback","bookSourceName":"Rollback source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            val store = LegadoCoreModelStore(db)
            val original = app.badcat.engine.LegadoUpstreamModelJson.decodeSearchBook(
                """{
                    "bookUrl":"search-existing",
                    "origin":"source-rollback",
                    "originName":"Rollback source",
                    "name":"Original title",
                    "futureSearch":{"revision":1}
                }"""
            )
            store.saveSearchBooks(listOf(original))
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_search_batch_item
                BEFORE INSERT ON searchBooks
                WHEN NEW.bookUrl = 'search-fail'
                BEGIN
                    SELECT RAISE(ABORT, 'forced SearchBook batch failure');
                END
                """.trimIndent()
            )

            val updated = app.badcat.engine.LegadoUpstreamModelJson.decodeSearchBook(
                """{
                    "bookUrl":"search-existing",
                    "origin":"source-rollback",
                    "originName":"Rollback source",
                    "name":"Updated title",
                    "futureSearch":{"revision":2}
                }"""
            )
            val rejected = app.badcat.engine.LegadoUpstreamModelJson.decodeSearchBook(
                """{
                    "bookUrl":"search-fail",
                    "origin":"source-rollback",
                    "originName":"Rollback source",
                    "name":"Rejected title"
                }"""
            )
            val failure = runCatching { store.saveSearchBooks(listOf(updated, rejected)) }
            assertTrue(failure.isFailure)

            val persisted = store.searchBooks("source-rollback").single()
            assertEquals("Original title", persisted.name)
            assertEquals(
                1,
                JsonParser.parseString(persisted.rawJson).asJsonObject
                    .getAsJsonObject("futureSearch").get("revision").asInt,
            )
            assertNull(db.searchBooks().get("search-fail"))
            assertNull(db.searchBookRaw().get("search-fail"))
            assertEquals(
                1,
                JsonParser.parseString(
                    db.searchBookRaw().get("search-existing")!!.rawJson
                ).asJsonObject.getAsJsonObject("futureSearch").get("revision").asInt,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun bookSourceImportFailureRollsBackEarlierTypedAndRawRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val seeded = catalog.importJson(
                """[{
                    "bookSourceUrl":"source-rollback",
                    "bookSourceName":"Original source",
                    "futureSource":{"revision":1}
                }]"""
            )
            assertTrue(seeded is app.badcat.engine.EngineResult.Success)

            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_book_source_batch_item
                BEFORE INSERT ON book_sources
                WHEN NEW.bookSourceUrl = 'source-fail'
                BEGIN
                    SELECT RAISE(ABORT, 'forced BookSource batch failure');
                END
                """.trimIndent()
            )

            val failed = catalog.importJson(
                """[
                    {
                        "bookSourceUrl":"source-rollback",
                        "bookSourceName":"Updated source",
                        "futureSource":{"revision":2}
                    },
                    {
                        "bookSourceUrl":"source-fail",
                        "bookSourceName":"Rejected source"
                    }
                ]"""
            )
            assertTrue(failed is app.badcat.engine.EngineResult.Failure)

            val exported = catalog.exportJson()
            assertTrue(exported is app.badcat.engine.EngineResult.Success)
            val rows = JsonParser.parseString(
                (exported as app.badcat.engine.EngineResult.Success).value
            ).asJsonArray
            assertEquals(1, rows.size())
            assertEquals("Original source", rows[0].asJsonObject.get("bookSourceName").asString)
            assertEquals(
                1,
                rows[0].asJsonObject.getAsJsonObject("futureSource").get("revision").asInt,
            )
            assertNull(db.bookSources().get("source-fail"))
            assertNull(db.bookSourceRaw().get("source-fail"))
            assertEquals(
                1,
                JsonParser.parseString(
                    db.bookSourceRaw().get("source-rollback")!!.rawJson
                ).asJsonObject.getAsJsonObject("futureSource").get("revision").asInt,
            )
        } finally {
            db.close()
        }
    }


    @Test
    fun bookSourceStatusUpdateRollsBackTypedFlagWhenRawSnapshotWriteFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val seeded = catalog.importJson(
                """[{
                    "bookSourceUrl":"source-status-rollback",
                    "bookSourceName":"Status source",
                    "enabled":true,
                    "futureSource":{"revision":4}
                }]"""
            )
            assertTrue(seeded is app.badcat.engine.EngineResult.Success)
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_book_source_raw_status_write
                BEFORE INSERT ON legado_book_source_raw
                WHEN NEW.sourceId = 'source-status-rollback'
                BEGIN
                    SELECT RAISE(ABORT, 'forced raw snapshot write failure');
                END
                """.trimIndent()
            )

            val result = catalog.setEnabled("source-status-rollback", false)
            assertTrue(result is app.badcat.engine.EngineResult.Failure)

            val exported = catalog.exportJson()
            assertTrue(exported is app.badcat.engine.EngineResult.Success)
            val source = JsonParser.parseString(
                (exported as app.badcat.engine.EngineResult.Success).value
            ).asJsonArray.single().asJsonObject
            assertEquals(true, source.get("enabled").asBoolean)
            assertEquals(
                4,
                source.getAsJsonObject("futureSource").get("revision").asInt,
            )
            assertEquals(
                true,
                db.bookSources().get("source-status-rollback")!!.enabled,
            )
            assertEquals(
                4,
                JsonParser.parseString(
                    db.bookSourceRaw().get("source-status-rollback")!!.rawJson
                ).asJsonObject.getAsJsonObject("futureSource").get("revision").asInt,
            )
        } finally {
            db.close()
        }
    }


    @Test
    fun bookSaveRollsBackTypedUpdateWhenRawSnapshotWriteFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val original = LegadoUpstreamModelJson.decodeBook(
                """{
                    "bookUrl":"book-save-rollback",
                    "name":"Original book",
                    "author":"Author",
                    "futureBook":{"revision":1}
                }"""
            )
            store.saveBook(original)
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_book_raw_snapshot_write
                BEFORE INSERT ON legado_book_raw
                WHEN NEW.bookUrl = 'book-save-rollback'
                BEGIN
                    SELECT RAISE(ABORT, 'forced Book raw snapshot failure');
                END
                """.trimIndent()
            )

            val updated = LegadoUpstreamModelJson.decodeBook(
                """{
                    "bookUrl":"book-save-rollback",
                    "name":"Updated book",
                    "author":"Author",
                    "futureBook":{"revision":2}
                }"""
            )
            val failure = runCatching { store.saveBook(updated) }
            assertTrue(failure.isFailure)

            val persisted = store.book("book-save-rollback")!!
            assertEquals("Original book", persisted.name)
            assertEquals(
                1,
                JsonParser.parseString(persisted.rawJson).asJsonObject
                    .getAsJsonObject("futureBook").get("revision").asInt,
            )
            assertEquals(
                1,
                JsonParser.parseString(
                    db.bookRaw().get("book-save-rollback")!!.rawJson
                ).asJsonObject.getAsJsonObject("futureBook").get("revision").asInt,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun bookAndTocReplacementRollsBackWhenChapterRawWriteFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            val originalBook = LegadoUpstreamModelJson.decodeBook(
                """{
                    "bookUrl":"book-toc-rollback",
                    "name":"Original book",
                    "author":"Author",
                    "futureBook":{"revision":1}
                }"""
            )
            val originalChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{
                    "url":"chapter-old",
                    "bookUrl":"book-toc-rollback",
                    "title":"Original chapter",
                    "index":0,
                    "futureChapter":{"revision":1}
                }"""
            )
            store.replaceBookAndChapters(originalBook, listOf(originalChapter))
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_new_chapter_raw_snapshot
                BEFORE INSERT ON legado_chapter_raw
                WHEN NEW.url = 'chapter-new'
                BEGIN
                    SELECT RAISE(ABORT, 'forced Chapter raw snapshot failure');
                END
                """.trimIndent()
            )

            val updatedBook = LegadoUpstreamModelJson.decodeBook(
                """{
                    "bookUrl":"book-toc-rollback",
                    "name":"Updated book",
                    "author":"Author",
                    "futureBook":{"revision":2}
                }"""
            )
            val updatedChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{
                    "url":"chapter-new",
                    "bookUrl":"book-toc-rollback",
                    "title":"Updated chapter",
                    "index":0,
                    "futureChapter":{"revision":2}
                }"""
            )
            val failure = runCatching {
                store.replaceBookAndChapters(updatedBook, listOf(updatedChapter))
            }
            assertTrue(failure.isFailure)

            val persistedBook = store.book("book-toc-rollback")!!
            assertEquals("Original book", persistedBook.name)
            assertEquals(
                1,
                JsonParser.parseString(persistedBook.rawJson).asJsonObject
                    .getAsJsonObject("futureBook").get("revision").asInt,
            )
            val persistedChapters = store.chapters("book-toc-rollback")
            assertEquals(listOf("chapter-old"), persistedChapters.map { it.url })
            assertEquals("Original chapter", persistedChapters.single().title)
            assertEquals(
                1,
                JsonParser.parseString(persistedChapters.single().rawJson).asJsonObject
                    .getAsJsonObject("futureChapter").get("revision").asInt,
            )
        } finally {
            db.close()
        }
    }



    @Test
    fun roomExportsPreserveOriginalBookChapterAndSearchBookWireDocuments() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val importedSource = catalog.importJson(
                """[{"bookSourceUrl":"export-source","bookSourceName":"Export source"}]"""
            )
            assertTrue(importedSource is app.badcat.engine.EngineResult.Success)

            val store = LegadoCoreModelStore(db)
            val bookJson = """{
                "bookUrl":"export-book",
                "name":"Export title",
                "author":"Export author",
                "futureBook":{"revision":11}
            }"""
            val book = LegadoUpstreamModelJson.decodeBook(bookJson)
            val chapterJson = """{
                "url":"export-chapter",
                "bookUrl":"export-book",
                "title":"Export chapter",
                "index":0,
                "futureChapter":{"revision":12}
            }"""
            val chapter = LegadoUpstreamModelJson.decodeBookChapter(chapterJson)
            store.replaceBookAndChapters(book, listOf(chapter))

            val searchJson = """{
                "bookUrl":"https://example.test/export-book",
                "origin":"export-source",
                "originName":"Export source",
                "name":"Search export",
                "author":"Export author",
                "futureSearch":{"revision":13}
            }"""
            store.saveSearchBooks(listOf(LegadoUpstreamModelJson.decodeSearchBook(searchJson)))

            val snapshot = store.exportBookSnapshotJson("export-book")
            val exportedBooks = store.exportBooksJson()
            val exportedChapters = snapshot.chaptersJson
            val exportedSearchBooks = store.exportSearchBooksJson("export-source")
            assertEquals(
                "Export title",
                JsonParser.parseString(snapshot.bookJson).asJsonObject.get("name").asString,
            )
            assertEquals(
                "Export chapter",
                JsonParser.parseString(snapshot.chaptersJson).asJsonArray.single()
                    .asJsonObject.get("title").asString,
            )
            assertTrue(runCatching { store.exportBookSnapshotJson("missing-book") }.isFailure)

            assertTrue(exportedBooks.contains("\n"))
            assertTrue(exportedBooks.contains("\"futureBook\""))
            assertTrue(exportedChapters.contains("\"futureChapter\""))
            assertTrue(exportedSearchBooks.contains("\"futureSearch\""))
            assertEquals(
                11,
                com.google.gson.JsonParser.parseString(exportedBooks).asJsonArray.single()
                    .asJsonObject.getAsJsonObject("futureBook").get("revision").asInt,
            )
            assertEquals(
                12,
                com.google.gson.JsonParser.parseString(exportedChapters).asJsonArray.single()
                    .asJsonObject.getAsJsonObject("futureChapter").get("revision").asInt,
            )
            assertEquals(
                13,
                com.google.gson.JsonParser.parseString(exportedSearchBooks).asJsonArray.single()
                    .asJsonObject.getAsJsonObject("futureSearch").get("revision").asInt,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun roomJsonImportsRoundTripBookTocAndSearchBookSnapshotsAtomically() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = app.badcat.engine.LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"json-import-source","bookSourceName":"JSON import source"}"""
            )
            db.bookSources().insertAll(listOf(LegadoRoomEntityMapper.bookSource(source)))
            db.bookSourceRaw().insertAll(
                listOf(LegadoBookSourceRawEntity(source.bookSourceUrl, source.rawJson))
            )
            val store = LegadoCoreModelStore(db)
            val booksJson = """[
                {
                    "bookUrl":"json-import-book",
                    "name":"Imported novel",
                    "author":"Author",
                    "futureBook":{"revision":21}
                }
            ]"""
            assertEquals(1, store.importBooksJson(booksJson))
            assertEquals(
                1,
                store.importBooksJson(
                    """{"bookUrl":"json-import-single-book","name":"Single object import","author":"Author","futureBook":{"revision":24}}"""
                ),
            )
            assertEquals("Single object import", store.book("json-import-single-book")!!.name)

            val chaptersJson = """[
                {
                    "url":"json-import-chapter",
                    "bookUrl":"json-import-book",
                    "title":"Imported chapter",
                    "index":0,
                    "futureChapter":{"revision":22}
                }
            ]"""
            store.importBookSnapshotJson(
                """{"bookUrl":"json-import-book","name":"Imported novel","author":"Author","futureBook":{"revision":21}}""",
                chaptersJson,
            )
            val searchJson = """[
                {
                    "bookUrl":"https://example.test/json-import-book",
                    "origin":"json-import-source",
                    "originName":"JSON import source",
                    "name":"Search result",
                    "author":"Author",
                    "futureSearch":{"revision":23}
                }
            ]"""
            assertEquals(1, store.importSearchBooksJson(searchJson))

            val exportedBooks = JsonParser.parseString(store.exportBooksJson()).asJsonArray
            assertEquals(2, exportedBooks.size())
            val exportedBook = exportedBooks.first {
                it.asJsonObject.get("bookUrl").asString == "json-import-book"
            }.asJsonObject
            val exportedChapter = JsonParser.parseString(store.exportChaptersJson("json-import-book"))
                .asJsonArray.single().asJsonObject
            val exportedSearch = JsonParser.parseString(store.exportSearchBooksJson("json-import-source"))
                .asJsonArray.single().asJsonObject
            assertEquals(21, exportedBook.getAsJsonObject("futureBook").get("revision").asInt)
            assertEquals(22, exportedChapter.getAsJsonObject("futureChapter").get("revision").asInt)
            assertEquals(23, exportedSearch.getAsJsonObject("futureSearch").get("revision").asInt)

            val invalidChapter = """[{"url":"wrong-owner","bookUrl":"another-book","title":"Wrong owner","index":0}]"""
            val failure = runCatching {
                store.importBookSnapshotJson(
                    """{"bookUrl":"json-import-book","name":"Changed","author":"Author"}""",
                    invalidChapter,
                )
            }
            assertTrue("Mismatched chapter owner must reject the snapshot", failure.isFailure)
            assertEquals("Imported novel", store.book("json-import-book")!!.name)
            assertEquals("Imported chapter", store.chapters("json-import-book").single().title)
        } finally {
            db.close()
        }
    }

    @Test
    fun roomBookJsonBatchImportRollsBackEveryRowWhenOneRawWriteFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            db.openHelper.writableDatabase.execSQL(
                """
                CREATE TRIGGER reject_second_book_raw_import
                BEFORE INSERT ON legado_book_raw
                WHEN NEW.bookUrl = 'json-import-rollback-second'
                BEGIN
                    SELECT RAISE(ABORT, 'forced JSON import failure');
                END
                """.trimIndent()
            )
            val batch = """[
                {"bookUrl":"json-import-rollback-first","name":"First","author":"Author","future":{"v":1}},
                {"bookUrl":"json-import-rollback-second","name":"Second","author":"Author","future":{"v":2}}
            ]"""
            val failure = runCatching { store.importBooksJson(batch) }
            assertTrue("A failed raw extension write must abort the whole import", failure.isFailure)
            assertEquals(null, db.books().get("json-import-rollback-first"))
            assertEquals(null, db.bookRaw().get("json-import-rollback-first"))
            assertEquals(null, db.books().get("json-import-rollback-second"))
            assertEquals(null, db.bookRaw().get("json-import-rollback-second"))
        } finally {
            db.close()
        }
    }

    @Test
    fun roomExportFailsClosedWhenBookRawExtensionIsMissing() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            store.saveBook(
                LegadoUpstreamModelJson.decodeBook(
                    """{"bookUrl":"export-missing-raw","name":"Book","author":"Author"}"""
                )
            )
            db.bookRaw().delete("export-missing-raw")

            val result = runCatching { store.exportBooksJson() }
            assertTrue(result.isFailure)
        } finally {
            db.close()
        }
    }


    @Test
    fun completeSnapshotExportKeepsAllFourModelFamiliesFromOneValidatedStore() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val importedSource = catalog.importJson(
                """{"bookSourceUrl":"complete-snapshot-source","bookSourceName":"Snapshot Source","futureSource":{"revision":11}}"""
            )
            assertTrue(importedSource is app.badcat.engine.EngineResult.Success)

            val store = LegadoCoreModelStore(db)
            store.importBookSnapshotJson(
                """{"bookUrl":"complete-snapshot-book","name":"Snapshot Book","author":"Author","futureBook":{"revision":12}}""",
                """[{"url":"complete-snapshot-chapter","bookUrl":"complete-snapshot-book","title":"Chapter","index":0,"futureChapter":{"revision":13}}]"""
            )
            store.importSearchBooksJson(
                """{"bookUrl":"complete-snapshot-search","origin":"complete-snapshot-source","originName":"Snapshot Source","name":"Search Result","author":"Author","tocUrl":"toc","futureSearch":{"revision":14}}"""
            )

            val snapshot = store.exportCompleteSnapshotJson()
            val sources = JsonParser.parseString(snapshot.bookSourcesJson).asJsonArray
            val books = JsonParser.parseString(snapshot.booksJson).asJsonArray
            val chapters = JsonParser.parseString(snapshot.chaptersJson).asJsonArray
            val searchBooks = JsonParser.parseString(snapshot.searchBooksJson).asJsonArray

            assertEquals(1, sources.size())
            assertEquals(11, sources[0].asJsonObject.getAsJsonObject("futureSource").get("revision").asInt)
            assertEquals(1, books.size())
            assertEquals(12, books[0].asJsonObject.getAsJsonObject("futureBook").get("revision").asInt)
            assertEquals(1, chapters.size())
            assertEquals(13, chapters[0].asJsonObject.getAsJsonObject("futureChapter").get("revision").asInt)
            assertEquals(1, searchBooks.size())
            assertEquals(14, searchBooks[0].asJsonObject.getAsJsonObject("futureSearch").get("revision").asInt)

            // Every model family is required for a complete backup. A missing raw
            // extension must stop export rather than silently emit a partial model.
            val sourceRaw = db.bookSourceRaw().get("complete-snapshot-source")!!
            db.bookSourceRaw().delete(sourceRaw.sourceId)
            assertTrue(runCatching { store.exportCompleteSnapshotJson() }.isFailure)
            db.bookSourceRaw().insertAll(listOf(sourceRaw))

            val bookRaw = db.bookRaw().get("complete-snapshot-book")!!
            db.bookRaw().delete(bookRaw.bookUrl)
            assertTrue(runCatching { store.exportCompleteSnapshotJson() }.isFailure)
            db.bookRaw().insert(bookRaw)

            val chapterRaw = db.chapterRaw().byBook("complete-snapshot-book").single()
            db.chapterRaw().delete(chapterRaw.bookUrl, chapterRaw.url)
            assertTrue(runCatching { store.exportCompleteSnapshotJson() }.isFailure)
            db.chapterRaw().insertAll(listOf(chapterRaw))

            val searchRaw = db.searchBookRaw().get("complete-snapshot-search")!!
            db.searchBookRaw().delete(searchRaw.bookUrl)
            assertTrue(runCatching { store.exportCompleteSnapshotJson() }.isFailure)
            db.searchBookRaw().insertAll(listOf(searchRaw))
        } finally {
            db.close()
        }
    }


    @Test
    fun completeSnapshotExportRejectsChapterAndSearchBookRowsWithMissingParents() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        try {
            val store = LegadoCoreModelStore(db)

            val orphanChapter = LegadoUpstreamModelJson.decodeBookChapter(
                """{"url":"orphan-parent-chapter","bookUrl":"missing-book-parent","title":"Orphan chapter","index":0,"futureChapter":{"keep":1}}"""
            )
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.chapters().insertAll(listOf(LegadoRoomEntityMapper.chapter(orphanChapter)))
            db.chapterRaw().insertAll(
                listOf(
                    LegadoBookChapterRawEntity(
                        orphanChapter.url,
                        orphanChapter.bookUrl,
                        LegadoUpstreamModelJson.encodeLossless(orphanChapter.rawJson, orphanChapter),
                    )
                )
            )
            sqlite.execSQL("PRAGMA foreign_keys = ON")
            assertTrue(
                "Complete export must reject a typed/raw Chapter whose Book parent is absent",
                runCatching { store.exportCompleteSnapshotJson() }.isFailure,
            )
            assertTrue(
                "Chapter reads must reject a missing Book parent",
                runCatching { store.chapters(orphanChapter.bookUrl) }.isFailure,
            )
            assertTrue(
                "Chapter exports must reject a missing Book parent",
                runCatching { store.exportChaptersJson(orphanChapter.bookUrl) }.isFailure,
            )

            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.chapters().deleteForBook(orphanChapter.bookUrl)
            db.chapterRaw().delete(orphanChapter.bookUrl, orphanChapter.url)
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            val orphanSearchBook = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"orphan-parent-search","origin":"missing-source-parent","originName":"Missing","name":"Orphan result","author":"Author","tocUrl":"toc","futureSearch":{"keep":2}}"""
            )
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            db.searchBooks().insertAll(listOf(LegadoRoomEntityMapper.searchBook(orphanSearchBook)))
            db.searchBookRaw().insertAll(
                listOf(
                    LegadoSearchBookRawEntity(
                        orphanSearchBook.bookUrl,
                        LegadoUpstreamModelJson.encodeLossless(orphanSearchBook.rawJson, orphanSearchBook),
                    )
                )
            )
            sqlite.execSQL("PRAGMA foreign_keys = ON")
            assertTrue(
                "Complete export must reject a typed/raw SearchBook whose BookSource parent is absent",
                runCatching { store.exportCompleteSnapshotJson() }.isFailure,
            )
            assertTrue(
                "SearchBook reads must reject a missing BookSource parent",
                runCatching { store.searchBooks(orphanSearchBook.origin) }.isFailure,
            )
            assertTrue(
                "SearchBook exports must reject a missing BookSource parent",
                runCatching { store.exportSearchBooksJson(orphanSearchBook.origin) }.isFailure,
            )
        } finally {
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            sqlite.execSQL("DELETE FROM chapters WHERE bookUrl = 'missing-book-parent'")
            sqlite.execSQL("DELETE FROM legado_chapter_raw WHERE bookUrl = 'missing-book-parent'")
            sqlite.execSQL("DELETE FROM searchBooks WHERE bookUrl = 'orphan-parent-search'")
            sqlite.execSQL("DELETE FROM legado_search_book_raw WHERE bookUrl = 'orphan-parent-search'")
            sqlite.execSQL("PRAGMA foreign_keys = ON")
            db.close()
        }
    }

    @Test
    fun completeSnapshotAndCatalogRejectOrphanedBookSourceRawRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val imported = catalog.importJson(
                """{"bookSourceUrl":"orphan-guard-source","bookSourceName":"Valid source"}"""
            )
            assertTrue(imported is app.badcat.engine.EngineResult.Success)

            // Simulate a damaged/externally modified database. SQLite normally
            // prevents this FK violation; the read paths must still detect it
            // rather than allowing an INNER JOIN to conceal the orphan.
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            sqlite.execSQL(
                "INSERT INTO legado_book_source_raw (sourceId, rawJson) VALUES ('orphan-source-row', '{}')"
            )
            assertTrue(db.bookSourceRaw().all().any { it.sourceId == "orphan-source-row" })

            val store = LegadoCoreModelStore(db)
            assertTrue(runCatching { store.exportCompleteSnapshotJson() }.isFailure)
            val catalogRead = catalog.all()
            assertTrue(catalogRead is app.badcat.engine.EngineResult.Failure)
            val removeMissingParent = catalog.remove("orphan-source-row")
            assertTrue(removeMissingParent is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSourceRaw().get("orphan-source-row"))

            // A missing source parent is not a safe no-op when SearchBook
            // children still point at it (for example after external FK bypass).
            store.saveSearchBooks(
                listOf(
                    LegadoUpstreamModelJson.decodeSearchBook(
                        """{"bookUrl":"missing-parent-search","origin":"missing-parent-source","name":"Orphan child"}"""
                    )
                )
            )
            val removeParentWithChildren = catalog.remove("missing-parent-source")
            assertTrue(removeParentWithChildren is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.searchBooks().get("missing-parent-search"))
            assertNotNull(db.searchBookRaw().get("missing-parent-search"))

            // A damaged raw-only SearchBook belonging to another source must
            // not block removal of this source: only its own cascade children
            // are relevant to the destructive operation.
            val targetSearch = LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"target-search-row","origin":"orphan-guard-source","name":"Target"}"""
            )
            store.saveSearchBooks(listOf(targetSearch))
            sqlite.execSQL(
                """INSERT INTO legado_search_book_raw (bookUrl, rawJson) VALUES ('unrelated-orphan-search', '{"bookUrl":"unrelated-orphan-search","origin":"different-source","name":"Orphan"}')"""
            )
            sqlite.execSQL(
                """INSERT INTO legado_search_book_raw (bookUrl, rawJson) VALUES ('target-orphan-search', '{"bookUrl":"target-orphan-search","origin":"orphan-guard-source","name":"Target orphan"}')"""
            )
            val blockedRemoval = catalog.remove("orphan-guard-source")
            assertTrue(blockedRemoval is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get("orphan-guard-source"))
            assertNotNull(db.searchBookRaw().get("target-orphan-search"))
            sqlite.execSQL("DELETE FROM legado_search_book_raw WHERE bookUrl = 'target-orphan-search'")
            // Re-enable FK enforcement before exercising real REPLACE cascade
            // semantics. Existing injected orphan rows remain available to prove
            // that an unrelated source's raw-only row does not block this import.
            sqlite.execSQL("PRAGMA foreign_keys = ON")

            // The unrelated orphan must not block replacement of this source.
            // REPLACE must still cascade-delete this source's old SearchBook rows.
            val replacement = catalog.importJson(
                """{"bookSourceUrl":"orphan-guard-source","bookSourceName":"Updated source"}"""
            )
            assertTrue("Source replacement failed: $replacement", replacement is app.badcat.engine.EngineResult.Success)
            assertNull(db.searchBooks().get("target-search-row"))
            assertNull(db.searchBookRaw().get("target-search-row"))
            assertNotNull(db.searchBookRaw().get("unrelated-orphan-search"))

            val removeTarget = catalog.remove("orphan-guard-source")
            assertTrue(removeTarget is app.badcat.engine.EngineResult.Success)
            assertNotNull(db.searchBookRaw().get("unrelated-orphan-search"))
        } finally {
            sqlite.execSQL("DELETE FROM legado_book_source_raw WHERE sourceId = 'orphan-source-row'")
            sqlite.execSQL("PRAGMA foreign_keys = ON")
            db.close()
        }
    }


    @Test
    fun modelStoreRejectsOrphanedBookChapterAndSearchBookRawRows() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val sqlite = db.openHelper.writableDatabase
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val imported = catalog.importJson(
                """{"bookSourceUrl":"orphan-model-source","bookSourceName":"Source"}"""
            )
            assertTrue(imported is app.badcat.engine.EngineResult.Success)

            val store = LegadoCoreModelStore(db)
            store.importBookSnapshotJson(
                """{"bookUrl":"orphan-model-book","name":"Book","author":"Author"}""",
                """[{"url":"orphan-model-chapter","bookUrl":"orphan-model-book","title":"Chapter","index":0}]"""
            )
            store.importSearchBooksJson(
                """{"bookUrl":"orphan-model-search","origin":"orphan-model-source","originName":"Source","name":"Search","author":"Author","tocUrl":"toc"}"""
            )

            // Inject raw-only rows with FK checks disabled to emulate an
            // interrupted/externally damaged database. Every model family
            // must surface the mismatch instead of silently dropping the row.
            sqlite.execSQL("PRAGMA foreign_keys = OFF")
            sqlite.execSQL("INSERT INTO legado_book_raw (bookUrl, rawJson) VALUES ('orphan-book-raw', '{}')")
            sqlite.execSQL("INSERT INTO legado_chapter_raw (url, bookUrl, rawJson) VALUES ('orphan-chapter-raw', 'orphan-model-book', '{}')")
            sqlite.execSQL("INSERT INTO legado_search_book_raw (bookUrl, rawJson) VALUES ('orphan-search-raw', '{}')")

            assertTrue(runCatching { store.book("orphan-book-raw") }.isFailure)
            assertTrue(runCatching { store.exportBooksJson() }.isFailure)
            // A missing typed parent must not make deleteBook silently ignore
            // a raw-only extension row.
            assertTrue(runCatching { store.deleteBook("orphan-book-raw") }.isFailure)
            assertTrue(
                runCatching {
                    store.saveBook(
                        LegadoUpstreamModelJson.decodeBook(
                            """{"bookUrl":"orphan-book-raw","name":"Replacement","author":"Author"}"""
                        )
                    )
                }.isFailure,
            )

            assertTrue(runCatching { store.chapters("orphan-model-book") }.isFailure)
            assertTrue(runCatching { store.exportChaptersJson("orphan-model-book") }.isFailure)

            assertTrue(runCatching { store.searchBooks("orphan-model-source") }.isFailure)
            assertTrue(runCatching { store.exportSearchBooksJson("orphan-model-source") }.isFailure)
            // Source deletion must also see raw-only SearchBook rows; checking
            // only typed children by origin would miss this orphan and leave a
            // broken extension row behind after the FK cascade.
            val removeWithOrphan = catalog.remove("orphan-model-source")
            assertTrue(removeWithOrphan is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get("orphan-model-source"))
            assertNotNull(db.searchBooks().get("orphan-model-search"))
            assertNotNull(db.searchBookRaw().get("orphan-search-raw"))
            // Importing an updated source also uses Room REPLACE and would
            // cascade-delete its SearchBook children. It must reject the
            // overwrite while any typed/raw child snapshot is inconsistent.
            val replaceWithOrphan = catalog.importJson(
                """{"bookSourceUrl":"orphan-model-source","bookSourceName":"Replacement source"}"""
            )
            assertTrue(replaceWithOrphan is app.badcat.engine.EngineResult.Failure)
            assertEquals("Source", db.bookSources().get("orphan-model-source")?.bookSourceName)
            assertNotNull(db.searchBooks().get("orphan-model-search"))
            assertNotNull(db.searchBookRaw().get("orphan-search-raw"))
            assertTrue(
                runCatching {
                    store.saveSearchBooks(
                        listOf(
                            LegadoUpstreamModelJson.decodeSearchBook(
                                """{"bookUrl":"orphan-search-raw","origin":"orphan-model-source","originName":"Source","name":"Replacement","author":"Author","tocUrl":"toc"}"""
                            )
                        )
                    )
                }.isFailure,
            )
        } finally {
            sqlite.execSQL("DELETE FROM legado_book_raw WHERE bookUrl = 'orphan-book-raw'")
            sqlite.execSQL("DELETE FROM legado_chapter_raw WHERE url = 'orphan-chapter-raw' AND bookUrl = 'orphan-model-book'")
            sqlite.execSQL("DELETE FROM legado_search_book_raw WHERE bookUrl = 'orphan-search-raw'")
            sqlite.execSQL("PRAGMA foreign_keys = ON")
            db.close()
        }
    }

    @Test
    fun bulkSourceRemovalValidatesAllTargetsBeforeAnyCascadeDelete() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val first = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"bulk-remove-a","bookSourceName":"A"}"""
            )
            val second = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"bulk-remove-b","bookSourceName":"B"}"""
            )
            db.bookSources().insertAll(
                listOf(
                    LegadoRoomEntityMapper.bookSource(first),
                    LegadoRoomEntityMapper.bookSource(second),
                )
            )
            val secondRaw = LegadoBookSourceRawEntity("bulk-remove-b", second.rawJson)
            db.bookSourceRaw().insertAll(
                listOf(
                    LegadoBookSourceRawEntity("bulk-remove-a", first.rawJson),
                    secondRaw,
                )
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            db.bookSourceRaw().delete("bulk-remove-b")
            val rejected = catalog.removeAll(listOf("bulk-remove-a", "bulk-remove-b"))
            assertTrue(rejected is app.badcat.engine.EngineResult.Failure)
            assertNotNull(db.bookSources().get("bulk-remove-a"))
            assertNotNull(db.bookSources().get("bulk-remove-b"))

            db.bookSourceRaw().insertAll(listOf(secondRaw))
            val removed = catalog.removeAll(listOf("bulk-remove-a", "bulk-remove-b"))
            assertTrue(removed is app.badcat.engine.EngineResult.Success)
            assertEquals(2, (removed as app.badcat.engine.EngineResult.Success).value)
            assertNull(db.bookSources().get("bulk-remove-a"))
            assertNull(db.bookSources().get("bulk-remove-b"))
        } finally {
            db.close()
        }
    }

    @Test
    fun sourceOrderRepairPreservesUnknownJsonFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val first = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"order-repair-a","bookSourceName":"A","customOrder":100001,"futureSource":{"keep":"alpha"}}"""
            )
            val second = LegadoUpstreamBookSource.decode(
                """{"bookSourceUrl":"order-repair-b","bookSourceName":"B","customOrder":100001,"futureSource":{"keep":"beta"}}"""
            )
            db.bookSources().insertAll(
                listOf(
                    LegadoRoomEntityMapper.bookSource(first),
                    LegadoRoomEntityMapper.bookSource(second),
                )
            )
            db.bookSourceRaw().insertAll(
                listOf(
                    LegadoBookSourceRawEntity("order-repair-a", first.rawJson),
                    LegadoBookSourceRawEntity("order-repair-b", second.rawJson),
                )
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)

            val adjusted = catalog.adjustSortNumber()
            assertTrue(adjusted is app.badcat.engine.EngineResult.Success)
            val allResult = catalog.all()
            assertTrue(allResult is app.badcat.engine.EngineResult.Success)
            val all = (allResult as app.badcat.engine.EngineResult.Success).value
            assertEquals(listOf(0, 1), all.map { it.customOrder })

            val firstWire = JsonParser.parseString(
                db.bookSourceRaw().get("order-repair-a")!!.rawJson
            ).asJsonObject
            val secondWire = JsonParser.parseString(
                db.bookSourceRaw().get("order-repair-b")!!.rawJson
            ).asJsonObject
            assertEquals("alpha", firstWire.getAsJsonObject("futureSource").get("keep").asString)
            assertEquals("beta", secondWire.getAsJsonObject("futureSource").get("keep").asString)
        } finally {
            db.close()
        }
    }



    @Test
    fun runtimeBookUpdateUsesStoredProjectionBaselineAndKeepsUnknownFields() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val store = LegadoCoreModelStore(db)
            store.saveBookBlocking(
                LegadoUpstreamModelJson.decodeBook(
                    """{"bookUrl":"runtime-update-book","name":"Before","author":"Author","futureBookField":{"keep":true}}"""
                )
            )

            val runtime = store.bookBlocking("runtime-update-book")!!
                .toRuntimeBook()
                .copy(name = "After")
            store.saveBookBlocking(runtime.toLegadoBook())

            var persisted = store.bookBlocking("runtime-update-book")!!
            assertEquals("After", persisted.name)

            // The suspend save path must use the same stored baseline semantics.
            runBlocking { store.saveBook(persisted.toRuntimeBook().copy(name = "After suspend").toLegadoBook()) }
            persisted = store.bookBlocking("runtime-update-book")!!
            assertEquals("After suspend", persisted.name)

            // TOC replacement also rewrites the parent Book snapshot.
            store.replaceBookAndChaptersBlocking(
                persisted.toRuntimeBook().copy(name = "After replace").toLegadoBook(),
                emptyList(),
                "runtime-update-book",
            )
            persisted = store.bookBlocking("runtime-update-book")!!
            assertEquals("After replace", persisted.name)

            val wire = JsonParser.parseString(persisted.rawJson).asJsonObject
            assertEquals("After replace", wire.get("name").asString)
            assertTrue(wire.getAsJsonObject("futureBookField").get("keep").asBoolean)
            assertFalse(wire.has("latestChapterTime"))
            assertFalse(wire.has("lastCheckTime"))
            assertFalse(wire.has("durChapterTime"))
        } finally {
            db.close()
        }
    }


}
