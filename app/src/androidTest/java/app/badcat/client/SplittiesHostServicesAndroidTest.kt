package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import splitties.init.appCtx
import splitties.systemservices.downloadManager

@RunWith(AndroidJUnit4::class)
class SplittiesHostServicesAndroidTest {
    @Test
    fun appContextIsTheInstalledApplicationContext() {
        val installed = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(installed.packageName, appCtx.packageName)
        assertEquals(installed.applicationContext, appCtx)
    }

    @Test
    fun downloadManagerIsAvailableFromApplicationContext() {
        assertNotNull(appCtx.downloadManager)
    }
}
