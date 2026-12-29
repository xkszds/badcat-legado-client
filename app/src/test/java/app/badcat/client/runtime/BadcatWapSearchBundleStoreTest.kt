package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.badcat.engine.EngineResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
class BadcatWapSearchBundleStoreTest {
    @Test
    fun loadsOriginalFourEngineBundleFromVerifiedPackagedAssetAndCachesIt() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val loaded = BadcatWapSearchBundleStore.load(context)

        assertTrue("Expected the original WAP bundle to load", loaded is EngineResult.Success)
        val script = (loaded as EngineResult.Success).value
        assertEquals(
            BadcatWapSearchBundleStore.SCRIPT_BYTE_COUNT,
            script.toByteArray(StandardCharsets.UTF_8).size,
        )
        assertTrue(script.contains("onBookInfo"))
        assertTrue(script.contains("BaiduInjector"))
        assertTrue(script.contains("SogouInjector"))
        assertTrue(script.contains("SmInjector"))
        assertTrue(script.contains("SoInjector"))
        assertNotNull(BadcatWapSearchBundleStore.current())
        assertTrue(BadcatWapSearchBundleStore.current() === script)
    }
}
