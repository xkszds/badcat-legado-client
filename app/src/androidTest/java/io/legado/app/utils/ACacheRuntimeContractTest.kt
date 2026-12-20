package io.legado.app.utils

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.legado.app.help.config.AppConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ACacheRuntimeContractTest {
    @Test
    fun stringValuesRoundTripAndRemoveFromNamedCache() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AppConfig.install(context)
        val cache = ACache.get("badcat-explore-cache-test-${System.currentTimeMillis()}")
        cache.put("kind-key", "[{\"title\":\"Fantasy\"}]")
        assertEquals("[{\"title\":\"Fantasy\"}]", cache.getAsString("kind-key"))
        cache.remove("kind-key")
        assertNull(cache.getAsString("kind-key"))
    }
}
