package app.badcat.client.runtime

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SharedPreferencesSourceLoginSessionStoreTest {
    @Test
    fun encryptedLoginInfoAndHeadersSurviveStoreRecreationAndClearPerSource() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val androidId = Settings.System.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID,
        )
        assumeTrue("Android ID must contain the 16 characters required by pinned Legado AES", (androidId?.length ?: 0) >= 16)

        val sourceA = "login-persistence-source-a"
        val sourceB = "login-persistence-source-b"
        val preferences = context.getSharedPreferences(
            "badcat_legado_source_login_session",
            Context.MODE_PRIVATE,
        )
        val firstStore = SharedPreferencesSourceLoginSessionStore(context)
        firstStore.clearSource(sourceA)
        firstStore.clearSource(sourceB)
        val headerA = """{"Authorization":"Bearer source-a"}"""
        val infoA = """{"username":"reader-a","token":"secret-a"}"""
        val headerB = """{"Authorization":"Bearer source-b"}"""
        val infoB = """{"username":"reader-b","token":"secret-b"}"""

        try {
            firstStore.putLoginHeader(sourceA, headerA)
            firstStore.putLoginInfo(sourceA, infoA)
            firstStore.putLoginHeader(sourceB, headerB)
            firstStore.putLoginInfo(sourceB, infoB)

            val encryptedA = preferences.getString("info_$sourceA", null)
            assertNotNull(encryptedA)
            assertNotEquals(infoA, encryptedA)
            assertTrue(preferences.getBoolean("info_encrypted_$sourceA", false))

            // A newly constructed store reads the same app-private durable state,
            // matching the process-recreation boundary rather than an in-memory cache.
            val recreatedStore = SharedPreferencesSourceLoginSessionStore(context)
            assertEquals(headerA, recreatedStore.getLoginHeader(sourceA))
            assertEquals(infoA, recreatedStore.getLoginInfo(sourceA))
            assertEquals(headerB, recreatedStore.getLoginHeader(sourceB))
            assertEquals(infoB, recreatedStore.getLoginInfo(sourceB))

            recreatedStore.clearSource(sourceA)
            assertNull(recreatedStore.getLoginHeader(sourceA))
            assertNull(recreatedStore.getLoginInfo(sourceA))
            assertEquals(headerB, recreatedStore.getLoginHeader(sourceB))
            assertEquals(infoB, recreatedStore.getLoginInfo(sourceB))
        } finally {
            firstStore.clearSource(sourceA)
            firstStore.clearSource(sourceB)
        }
    }
}
