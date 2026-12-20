package app.badcat.client.storage

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import io.legado.app.data.entities.BookSourceCheckState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoBookSourceCheckStateRoomTest {
    @Test
    fun sourceCheckStatePersistsAndCascadesWithProjectionOwner() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val source = LegadoBookSourceEntity(bookSourceUrl = "https://source.example/")
            db.bookSources().insertAll(listOf(source))
            val state = BookSourceCheckState(
                bookSourceUrl = source.bookSourceUrl,
                revision = "revision-1",
                sourceRevision = "source-revision-1",
                status = BookSourceCheckState.PASSED,
                checkedAt = 123L,
                detail = "ok",
            )
            val store = LegadoBookSourceCheckStateStore(db)
            store.save(state)
            assertEquals(state, store.get(source.bookSourceUrl))
            val part = db.sourceParts().get(source.bookSourceUrl)
            assertEquals("PASSED", part?.checkStatus)
            assertEquals("revision-1", part?.checkRevision)
            assertEquals("source-revision-1", part?.sourceRevision)
            db.bookSources().delete(source.bookSourceUrl)
            assertNull(db.bookSourceCheckStates().get(source.bookSourceUrl))
        } finally {
            db.close()
        }
    }
}
