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

@RunWith(RobolectricTestRunner::class)
class BadcatPpRuleCatalogStoreTest {

    @Test
    fun loadsPinnedCatalogFromPackagedAssetAndCachesVerifiedSnapshot() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val loaded = BadcatPpRuleCatalogStore.load(context)

        assertTrue("Expected the packaged PPRule catalog to load", loaded is EngineResult.Success)
        val catalog = (loaded as EngineResult.Success).value
        assertEquals(1, catalog.version)
        assertEquals(1583, catalog.items.size)
        assertNotNull(BadcatPpRuleCatalogStore.current())
        assertTrue(BadcatPpRuleCatalogStore.current() === catalog)
    }
}
