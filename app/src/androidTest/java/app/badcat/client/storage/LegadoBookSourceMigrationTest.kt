package app.badcat.client.storage

import android.content.Context
import android.util.AtomicFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.badcat.engine.EngineResult
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoBookSourceMigrationTest {
    @Test
    fun migrationIsAtomicIdempotentLastWriteWinsAndKeepsOriginalSnapshot() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacy = File(context.filesDir, "legado-book-sources.json")
        val backup = File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        legacy.delete()
        backup.delete()
        val original = """[
            {"bookSourceUrl":"https://source.example/","bookSourceName":"First","futureFirst":1},
            {"bookSourceUrl":"https://source.example/","bookSourceName":"Second","futureSecond":2}
        ]""".toByteArray(Charsets.UTF_8)
        writeAtomic(legacy, original)
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val first = catalog.all()
            assertTrue(first is EngineResult.Success)
            val second = catalog.all()
            assertTrue(second is EngineResult.Success)
            assertEquals(1, db.bookSources().all().size)
            assertEquals("Second", db.bookSources().all().single().bookSourceName)
            assertEquals(1, db.bookSourceRaw().all().size)
            val importedRaw = db.bookSourceRaw().all().single().rawJson
            assertTrue(importedRaw.contains("futureSecond"))
            assertTrue("Earlier duplicate snapshots must retain their unknown fields", importedRaw.contains("futureFirst"))
            val marker = db.migrationMarkers().get("legacy-book-source-catalog-v1")
            assertNotNull(marker)
            assertEquals(1, marker!!.importedCount)
            assertTrue(backup.exists())
            assertTrue(legacy.exists())
            assertTrue(original.contentEquals(legacy.readBytes()))
        } finally {
            db.close()
            legacy.delete()
            backup.delete()
        }
    }

    @Test
    fun malformedLegacyFileIsBackedUpAndCanBeRetriedWithoutMarker() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacy = File(context.filesDir, "legado-book-sources.json")
        val backup = File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        legacy.delete()
        backup.delete()
        val malformed = """[{"bookSourceUrl":""".toByteArray(Charsets.UTF_8)
        writeAtomic(legacy, malformed)
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            assertTrue(catalog.all() is EngineResult.Failure)
            assertEquals(null, db.migrationMarkers().get("legacy-book-source-catalog-v1"))
            assertTrue(legacy.exists())
            // Corrupt input must not occupy the one-time preserved backup slot.
            assertFalse(backup.exists())

            val valid = """{"bookSourceUrl":"https://recovered.example/","bookSourceName":"Recovered"}"""
                .toByteArray(Charsets.UTF_8)
            writeAtomic(legacy, valid)
            val recovered = catalog.all()
            assertTrue(recovered is EngineResult.Success)
            assertEquals(1, db.bookSources().all().size)
            assertNotNull(db.migrationMarkers().get("legacy-book-source-catalog-v1"))
            assertTrue(legacy.exists())
            assertTrue(backup.exists())
            assertTrue(valid.contentEquals(backup.readBytes()))
        } finally {
            db.close()
            legacy.delete()
            backup.delete()
        }
    }


    @Test
    fun databaseInsertFailureRollsBackRowsAndMarkerThenRetriesFromOriginalFile() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacy = File(context.filesDir, "legado-book-sources.json")
        val backup = File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        legacy.delete()
        backup.delete()
        val valid = """{"bookSourceUrl":"https://atomic.example/","bookSourceName":"Atomic"}"""
            .toByteArray(Charsets.UTF_8)
        writeAtomic(legacy, valid)
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER fail_book_source_insert BEFORE INSERT ON book_sources BEGIN SELECT RAISE(ABORT, 'injected failure'); END"
            )
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            assertTrue(catalog.all() is EngineResult.Failure)
            assertTrue(db.bookSources().all().isEmpty())
            assertTrue(db.bookSourceRaw().all().isEmpty())
            assertEquals(null, db.migrationMarkers().get("legacy-book-source-catalog-v1"))
            assertTrue(legacy.exists())
            assertTrue(backup.exists())
            assertTrue(valid.contentEquals(legacy.readBytes()))

            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_book_source_insert")
            assertTrue(catalog.all() is EngineResult.Success)
            assertEquals(1, db.bookSources().all().size)
            assertEquals(1, db.bookSourceRaw().all().size)
            assertNotNull(db.migrationMarkers().get("legacy-book-source-catalog-v1"))
        } finally {
            db.close()
            legacy.delete()
            backup.delete()
        }
    }

    private fun writeAtomic(file: File, bytes: ByteArray) {
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(bytes)
            output.flush()
            atomic.finishWrite(output)
        } catch (error: Exception) {
            atomic.failWrite(output)
            throw error
        }
    }

    @Test
    fun importingUpdatedSourceKeepsUnknownTopLevelAndNestedRuleFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacy = File(context.filesDir, "legado-book-sources.json")
        val backup = File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        legacy.delete()
        backup.delete()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            val first = catalog.importJson(
                """{"bookSourceUrl":"https://snapshot-source.example","bookSourceName":"Old","ruleSearch":{"bookList":"div.old","futureRule":{"keep":true}},"futureSource":{"keep":7}}"""
            )
            assertTrue(first is EngineResult.Success)

            val updated = catalog.importJson(
                """{"bookSourceUrl":"https://snapshot-source.example","bookSourceName":"New","ruleSearch":{"bookList":"div.new"}}"""
            )
            assertTrue(updated is EngineResult.Success)

            val raw = db.bookSourceRaw().get("https://snapshot-source.example")!!.rawJson
            val wire = com.google.gson.JsonParser.parseString(raw).asJsonObject
            assertEquals("New", wire.get("bookSourceName").asString)
            assertEquals("div.new", wire.getAsJsonObject("ruleSearch").get("bookList").asString)
            assertEquals(7, wire.getAsJsonObject("futureSource").get("keep").asInt)
            assertTrue(wire.getAsJsonObject("ruleSearch")
                .getAsJsonObject("futureRule").get("keep").asBoolean)
        } finally {
            db.close()
            legacy.delete()
            backup.delete()
        }
    }



    @Test
    fun togglingSourceEnabledUsesUpdateAndPreservesSearchResults() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacy = File(context.filesDir, "legado-book-sources.json")
        val backup = File(context.filesDir, "legado-book-sources.json.pre-room.bak")
        legacy.delete()
        backup.delete()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val catalog = LegadoRoomBookSourceCatalog(context, db)
            assertTrue(catalog.importJson(
                """{"bookSourceUrl":"https://toggle-source.example","bookSourceName":"Toggle","futureSource":{"keep":true}}"""
            ) is EngineResult.Success)
            val search = app.badcat.engine.LegadoUpstreamModelJson.decodeSearchBook(
                """{"bookUrl":"toggle-search","origin":"https://toggle-source.example","originName":"Toggle","name":"Result","author":"Author","tocUrl":"toc","futureSearch":{"keep":true}}"""
            )
            LegadoCoreModelStore(db).saveSearchBooks(listOf(search))

            assertTrue(catalog.setEnabled("https://toggle-source.example",false) is EngineResult.Success)
            assertEquals(1, db.searchBooks().bySource("https://toggle-source.example").size)
            val rawSource = com.google.gson.JsonParser.parseString(
                db.bookSourceRaw().get("https://toggle-source.example")!!.rawJson
            ).asJsonObject
            assertEquals(false, rawSource.get("enabled").asBoolean)
            assertTrue(rawSource.getAsJsonObject("futureSource").get("keep").asBoolean)
            assertNotNull(db.searchBookRaw().get("toggle-search"))
        } finally {
            db.close()
            legacy.delete()
            backup.delete()
        }
    }


}
