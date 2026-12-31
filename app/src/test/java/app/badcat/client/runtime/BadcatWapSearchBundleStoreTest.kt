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
import org.robolectric.annotation.Config
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeout

@RunWith(RobolectricTestRunner::class)
@Config(assetDir = "app/src/main/assets")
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
    @Test
    fun cancelledColdLoadWaiterDoesNotBlockOnTheBundleMutex() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val singleton = BadcatWapSearchBundleStore
        val cacheField = singleton.javaClass.getDeclaredField("cachedScript").apply {
            isAccessible = true
        }
        val mutexField = singleton.javaClass.getDeclaredField("loadMutex").apply {
            isAccessible = true
        }
        val previousCache = cacheField.get(singleton)
        val mutex = mutexField.get(singleton) as Mutex

        cacheField.set(singleton, null)
        mutex.lock()
        try {
            val entered = CompletableDeferred<Unit>()
            val waiter = launch(Dispatchers.IO) {
                entered.complete(Unit)
                BadcatWapSearchBundleStore.load(context)
            }
            entered.await()
            // Give the IO caller time to reach the already-held cold-load mutex.
            delay(50)
            withTimeout(2_000) {
                waiter.cancelAndJoin()
            }
            assertTrue("A cancelled mutex waiter must finish promptly", waiter.isCancelled)
        } finally {
            mutex.unlock()
            cacheField.set(singleton, previousCache)
        }
    }

}
