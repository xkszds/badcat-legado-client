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

@RunWith(RobolectricTestRunner::class)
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
        val items = catalog.items
        val seenHosts = HashSet<String>()
        items.forEach { item ->
            assertTrue("Duplicate bundled Host entry: ${item.host}", seenHosts.add(item.host))
        }
        assertEquals(1583, seenHosts.size)

        // Port numbers are deliberately excluded from Host matching. Distinct
        // catalog records that normalize to the same DNS host must therefore
        // fail closed as ambiguous instead of selecting an arbitrary rule.
        val normalizedHostGroups = items.groupBy { item ->
            runCatching {
                java.net.URI("https://${item.host}/").host?.lowercase()
            }.getOrNull() ?: item.host.lowercase()
        }
        normalizedHostGroups.forEach { (normalizedHost, entries) ->
            val selected = catalog.selectForUrl("https://$normalizedHost/__pprule_host_coverage__")
            if (entries.size == 1) {
                assertTrue("Expected unique Host lookup to succeed for ${entries.single().host}", selected is EngineResult.Success)
                val matched = (selected as EngineResult.Success).value
                assertNotNull("Expected exact Host rule for ${entries.single().host}", matched)
                assertEquals(
                    "Host lookup returned a different catalog entry for ${entries.single().host}",
                    entries.single().host,
                    matched?.host,
                )
            } else {
                assertTrue(
                    "Expected normalized duplicate Host entries to fail closed for $normalizedHost",
                    selected is EngineResult.Failure && selected.code == app.badcat.engine.EngineErrorCode.PARSE,
                )
            }
        }
        assertNotNull(BadcatPpRuleCatalogStore.current())
        assertTrue(BadcatPpRuleCatalogStore.current() === catalog)
    }
}
