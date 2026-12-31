package app.badcat.client.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.badcat.engine.EngineResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(assetDir = "app/src/main/assets")
class BadcatPpRuleCatalogStoreTest {

    @Test
    fun loadsPinnedCatalogAndEveryBundledHostResolvesToItsExactEntry() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val concurrentLoads = coroutineScope {
            List(12) {
                async(Dispatchers.IO) { BadcatPpRuleCatalogStore.load(context) }
            }.awaitAll()
        }

        assertTrue(
            "Expected every concurrent caller to load the packaged PPRule catalog",
            concurrentLoads.all { it is EngineResult.Success },
        )
        val catalog = (concurrentLoads.first() as EngineResult.Success).value
        assertTrue(
            "Concurrent callers must share the one process-wide immutable catalog snapshot",
            concurrentLoads.all { (it as EngineResult.Success).value === catalog },
        )
        assertEquals(1, catalog.version)
        assertEquals(1583, catalog.items.size)
        val seenHosts = HashSet<String>()
        catalog.items.forEach { item ->
            assertTrue("Duplicate bundled Host entry: ${item.host}", seenHosts.add(item.host))
            val selected = catalog.selectForUrl("https://${item.host}/__pprule_host_coverage__")
            assertTrue("Expected Host lookup to succeed for ${item.host}", selected is EngineResult.Success)
            val matched = (selected as EngineResult.Success).value
            assertNotNull("Expected exact Host rule for ${item.host}", matched)
            assertEquals("Host lookup returned a different catalog entry for ${item.host}", item.host, matched?.host)
        }
        assertEquals(1583, seenHosts.size)
        assertNotNull(BadcatPpRuleCatalogStore.current())
        assertTrue(BadcatPpRuleCatalogStore.current() === catalog)
    }
}
