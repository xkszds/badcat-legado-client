package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.badcat.engine.EngineResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BadcatPpRuleCatalogStoreTest {

    @Test
    fun loadsPinnedCatalogAndEveryBundledHostResolvesToItsExactEntry() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val loaded = BadcatPpRuleCatalogStore.load(context)

        assertTrue("Expected the packaged PPRule catalog to load", loaded is EngineResult.Success)
        val catalog = (loaded as EngineResult.Success).value
        assertEquals(1, catalog.version)
        assertEquals(1583, catalog.items.size)
        val seenHosts = HashSet<String>()
        catalog.items.forEach { item ->
            assertTrue("Duplicate bundled Host entry: ${item.host}", seenHosts.add(item.host))
            val selected = catalog.selectForUrl("https://${item.host}/__pprule_host_coverage__")
            assertTrue("Expected Host lookup to succeed for ${item.host}", selected is EngineResult.Success)
            val matched = (selected as EngineResult.Success).value
            assertNotNull("Expected exact Host rule for ${item.host}", matched)
            assertSame("Host lookup returned a different catalog entry for ${item.host}", item, matched)
        }
        assertEquals(1583, seenHosts.size)
        assertNotNull(BadcatPpRuleCatalogStore.current())
        assertTrue(BadcatPpRuleCatalogStore.current() === catalog)
    }
}
