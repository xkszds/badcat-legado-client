package app.badcat.client

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BadcatRuntimeHostAndroidTest {
    @Test
    fun applicationHostSharesOneFactoryEngineAndGlobalRegistry() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val firstFactory = BadcatRuntimeBootstrap.factory(context)
        val firstEngine = firstFactory.create()
        val secondFactory = BadcatRuntimeBootstrap.factory(context)
        val secondEngine = BadcatRuntimeBootstrap.engine(context)

        assertSame("Activities and background work must borrow one host factory", firstFactory, secondFactory)
        assertSame("The factory must not replace its engine on repeated create calls", firstEngine, secondEngine)
        assertSame("The global image/task bridges must reference the same production engine",
            firstEngine, BadcatReadingEngineRegistry.current())
        assertTrue(BadcatRuntimeBootstrap.isReady())
    }
}
