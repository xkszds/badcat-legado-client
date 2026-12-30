package app.badcat.client.storage

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.data.entities.Server
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegadoServerRoomTest {
    @Test
    fun serverDaoRoundTripsPinnedWebDavConfiguration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LegadoCoreDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val expected = Server(
                id = 42L,
                name = "Primary WebDAV",
                type = Server.TYPE.WEBDAV,
                config = """{"url":"https://dav.example/","username":"reader","password":"secret"}""",
                sortNumber = 3,
            )
            db.serverDao().insert(expected)
            val actual = db.serverDao().get(42L)!!
            assertEquals(expected, actual)
            assertEquals("reader", actual.getWebDavConfig()!!.username)
            assertEquals("secret", actual.getWebDavConfig()!!.password)
            assertEquals("https://dav.example/", actual.getWebDavConfig()!!.url)
            assertEquals(listOf(expected), db.serverDao().all())
        } finally {
            db.close()
        }
    }
}
