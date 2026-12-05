package app.badcat.client.runtime

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceNavigationPolicyTest {
    @Test
    fun suppressionRequiresBothTheSettingAndTheOperationContextMarker() = runBlocking {
        val normalContext = currentCoroutineContext()
        assertFalse(shouldSuppressSourceNavigation(false, normalContext))
        assertFalse(shouldSuppressSourceNavigation(true, normalContext))

        withContext(SuppressSourceNavigation) {
            val restrictedContext = currentCoroutineContext()
            assertFalse(shouldSuppressSourceNavigation(false, restrictedContext))
            assertTrue(shouldSuppressSourceNavigation(true, restrictedContext))
        }
    }
}
